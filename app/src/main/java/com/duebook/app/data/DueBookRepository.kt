package com.duebook.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.duebook.app.auth.DriveAuthOutcome
import com.duebook.app.auth.GoogleDriveAuthHelper
import com.duebook.app.data.backup.BackupSerializer
import com.duebook.app.data.backup.DriveHttpException
import com.duebook.app.data.backup.GoogleDriveBackupClient
import com.duebook.app.data.local.DueBookDatabase
import com.duebook.app.data.local.LedgerEntity
import com.duebook.app.data.local.LedgerEntryEntity
import com.duebook.app.data.local.ProfileEntity
import com.duebook.app.model.BackupState
import com.duebook.app.model.DriveBackupSummary
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.model.UserProfile
import com.duebook.app.util.ExpressionEvaluator.roundToCents
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

/**
 * Local-first repository backed by Room SQLite.
 * All UI reads and writes execute instantly on device.
 * When Google Drive is connected, changes automatically back up to the user's hidden
 * `appDataFolder` after a short debounce (and retry automatically on next app start if offline).
 */
class DueBookRepository(
    private val context: Context,
    private val database: DueBookDatabase,
    private val driveClient: GoogleDriveBackupClient = GoogleDriveBackupClient()
) {
    private val dao = database.dueBookDao()
    private val backupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val backupMutex = Mutex()
    private val dataVersion = AtomicLong(0L)
    private var debounceBackupJob: Job? = null

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    companion object {
        const val MAX_NAME_LENGTH = 60
        const val MAX_PHONE_LENGTH = 25
        const val MAX_ADDRESS_LENGTH = 120
        const val MAX_NOTE_LENGTH = 200
        const val MAX_EXPRESSION_LENGTH = 120
        const val MAX_SINGLE_AMOUNT = 100_000_000.0
        const val MAX_TOTAL_AMOUNT = 1_000_000_000.0
        const val MAX_DATE_MILLIS = 4_102_444_800_000L
        private const val AUTO_BACKUP_DEBOUNCE_MS = 4000L
        private const val TAG = "DueBookRepo"

        @Volatile
        private var INSTANCE: DueBookRepository? = null

        fun getInstance(context: Context): DueBookRepository {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                INSTANCE ?: DueBookRepository(
                    context = appContext,
                    database = DueBookDatabase.getInstance(appContext)
                ).also { INSTANCE = it }
            }
        }
    }

    private fun newLocalId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    // -------------------- Reactive Local Flows (Room) --------------------

    fun observeProfile(): Flow<UserProfile> = dao.observeProfile().map { entity ->
        entity?.toDomain() ?: UserProfile()
    }

    fun observeLedgers(): Flow<List<Ledger>> = dao.observeLedgers().map { list ->
        list.map { it.toDomain() }
    }

    fun observeLedger(ledgerId: String): Flow<Ledger?> = dao.observeLedger(ledgerId).map { entity ->
        entity?.toDomain()
    }

    fun observeEntries(ledgerId: String): Flow<List<LedgerEntry>> =
        dao.observeEntries(ledgerId).map { list -> list.map { it.toDomain() } }

    // -------------------- Profile & Customization (Local) --------------------

    suspend fun updateProfile(
        displayName: String? = null,
        bio: String? = null,
        themeMode: ThemeMode? = null,
        sortOrder: SortOrder? = null,
        compactCards: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val shouldMarkBackup = database.withTransaction {
            val current = dao.getProfileOnce() ?: ProfileEntity()
            val updated = current.copy(
                displayName = displayName?.trim()?.take(50) ?: current.displayName,
                bio = bio?.trim()?.take(100) ?: current.bio,
                themeMode = themeMode?.name ?: current.themeMode,
                sortOrder = sortOrder?.name ?: current.sortOrder,
                compactCards = compactCards ?: current.compactCards,
                hasPendingBackup = if (current.googleEmail.isNotBlank()) true else current.hasPendingBackup
            )
            dao.upsertProfile(updated)
            updated.googleEmail.isNotBlank()
        }
        if (shouldMarkBackup) {
            onLocalDataChanged()
        }
    }

    suspend fun saveCustomAvatar(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            val tempFile = File(context.filesDir, "profile_avatar_tmp_$timestamp.jpg")
            val finalFile = File(context.filesDir, "profile_avatar_$timestamp.jpg")

            val decoded = decodeSampledBitmap(sourceUri, maxSizePx = 512)
            if (decoded != null) {
                try {
                    tempFile.outputStream().use { out ->
                        decoded.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                } finally {
                    decoded.recycle()
                }
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))
            }

            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val oldPath = database.withTransaction {
                val current = dao.getProfileOnce() ?: ProfileEntity()
                dao.upsertProfile(current.copy(customAvatarPath = finalFile.absolutePath))
                current.customAvatarPath
            }
            if (!oldPath.isNullOrBlank() && oldPath != finalFile.absolutePath) {
                runCatching { File(oldPath).delete() }
            }
            Result.success(finalFile.absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save custom avatar", e)
            Result.failure(e)
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxSizePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxSizePx * 2 || (bounds.outHeight / sampleSize) > maxSizePx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val maxDim = maxOf(raw.width, raw.height)
            if (maxDim <= maxSizePx) return raw

            val scale = maxSizePx.toFloat() / maxDim.toFloat()
            val targetW = (raw.width * scale).toInt().coerceAtLeast(1)
            val targetH = (raw.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
            if (scaled !== raw) raw.recycle()
            scaled
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearCustomAvatar() = withContext(Dispatchers.IO) {
        val oldPath = database.withTransaction {
            val current = dao.getProfileOnce() ?: ProfileEntity()
            dao.upsertProfile(current.copy(customAvatarPath = null))
            current.customAvatarPath
        }
        if (!oldPath.isNullOrBlank()) {
            runCatching { File(oldPath).delete() }
        }
    }

    // -------------------- Ledger Mutations --------------------

    suspend fun createLedger(
        name: String,
        category: LedgerCategory,
        openingDue: Double,
        phone: String?,
        address: String?,
        note: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val trimmedName = name.trim()
            val trimmedPhone = phone?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedAddress = address?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeOpening = roundToCents(openingDue)

            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Account name must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(safeOpening in 0.0..MAX_SINGLE_AMOUNT) { "Previous due must be a valid amount." }
            if (trimmedPhone != null) require(trimmedPhone.length <= MAX_PHONE_LENGTH) { "Phone is too long." }
            if (trimmedAddress != null) require(trimmedAddress.length <= MAX_ADDRESS_LENGTH) { "Address is too long." }
            if (trimmedNote != null) require(trimmedNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val now = System.currentTimeMillis()
            val id = newLocalId()
            database.withTransaction {
                dao.upsertLedger(
                    LedgerEntity(
                        id = id,
                        name = trimmedName,
                        category = category.name,
                        phone = trimmedPhone,
                        address = trimmedAddress,
                        note = trimmedNote,
                        openingDue = safeOpening,
                        totalDueAdded = 0.0,
                        totalPaid = 0.0,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateLedger(
        ledgerId: String,
        name: String,
        category: LedgerCategory,
        openingDue: Double,
        phone: String?,
        address: String?,
        note: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmedName = name.trim()
            val trimmedPhone = phone?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedAddress = address?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeOpening = roundToCents(openingDue)

            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Account name must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(safeOpening in 0.0..MAX_SINGLE_AMOUNT) { "Previous due must be a valid amount." }
            if (trimmedPhone != null) require(trimmedPhone.length <= MAX_PHONE_LENGTH) { "Phone is too long." }
            if (trimmedAddress != null) require(trimmedAddress.length <= MAX_ADDRESS_LENGTH) { "Address is too long." }
            if (trimmedNote != null) require(trimmedNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            database.withTransaction {
                val existing = dao.getLedgerById(ledgerId)
                    ?: throw IllegalStateException("Account not found.")
                dao.upsertLedger(
                    existing.copy(
                        name = trimmedName,
                        category = category.name,
                        phone = trimmedPhone,
                        address = trimmedAddress,
                        note = trimmedNote,
                        openingDue = safeOpening,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLedger(ledgerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                dao.deleteLedger(ledgerId)
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------- Entry Mutations --------------------

    suspend fun addEntry(
        ledgerId: String,
        type: EntryType,
        amount: Double,
        expression: String?,
        note: String?,
        entryDateMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val safeAmount = roundToCents(amount)
            val safeExpr = expression?.trim()?.takeIf { it.isNotEmpty() }
            val safeNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeDate = entryDateMillis.coerceIn(1L, MAX_DATE_MILLIS)

            require(safeAmount > 0.0 && safeAmount <= MAX_SINGLE_AMOUNT) {
                "Amount must be greater than zero."
            }
            if (safeExpr != null) require(safeExpr.length <= MAX_EXPRESSION_LENGTH) { "Calculation is too long." }
            if (safeNote != null) require(safeNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val now = System.currentTimeMillis()
            database.withTransaction {
                val parent = dao.getLedgerById(ledgerId)
                    ?: throw IllegalStateException("This ledger account no longer exists.")

                dao.upsertEntry(
                    LedgerEntryEntity(
                        id = newLocalId(),
                        ledgerId = ledgerId,
                        type = type.name,
                        amount = safeAmount,
                        expression = safeExpr,
                        note = safeNote,
                        entryDateMillis = safeDate,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                recalculateAndSaveLedgerTotals(parent, now)
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateEntry(
        ledgerId: String,
        entryId: String,
        newType: EntryType,
        newAmount: Double,
        newExpression: String?,
        newNote: String?,
        newDateMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val safeAmount = roundToCents(newAmount)
            val safeExpr = newExpression?.trim()?.takeIf { it.isNotEmpty() }
            val safeNote = newNote?.trim()?.takeIf { it.isNotEmpty() }
            val safeDate = newDateMillis.coerceIn(1L, MAX_DATE_MILLIS)

            require(safeAmount > 0.0 && safeAmount <= MAX_SINGLE_AMOUNT) {
                "Amount must be greater than zero."
            }
            if (safeExpr != null) require(safeExpr.length <= MAX_EXPRESSION_LENGTH) { "Calculation is too long." }
            if (safeNote != null) require(safeNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val now = System.currentTimeMillis()
            database.withTransaction {
                val parent = dao.getLedgerById(ledgerId)
                    ?: throw IllegalStateException("This ledger account no longer exists.")
                val existing = dao.getEntryById(entryId)
                    ?: throw IllegalStateException("This record no longer exists.")

                dao.upsertEntry(
                    existing.copy(
                        type = newType.name,
                        amount = safeAmount,
                        expression = safeExpr,
                        note = safeNote,
                        entryDateMillis = safeDate,
                        updatedAtMillis = now
                    )
                )
                recalculateAndSaveLedgerTotals(parent, now)
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(ledgerId: String, entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            database.withTransaction {
                val parent = dao.getLedgerById(ledgerId) ?: return@withTransaction
                dao.deleteEntry(entryId)
                recalculateAndSaveLedgerTotals(parent, now)
                markPendingBackupIfConnectedLocked()
            }
            onLocalDataChanged()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recalculateAndSaveLedgerTotals(ledger: LedgerEntity, nowMillis: Long) {
        val entries = dao.getEntriesForLedger(ledger.id)
        var dueAdded = 0.0
        var paid = 0.0
        for (item in entries) {
            if (item.type == EntryType.DUE.name) dueAdded += item.amount else paid += item.amount
        }
        val safeDue = max(0.0, roundToCents(dueAdded))
        val safePaid = max(0.0, roundToCents(paid))
        require(safeDue <= MAX_TOTAL_AMOUNT && safePaid <= MAX_TOTAL_AMOUNT) {
            "Ledger total exceeds the maximum supported limit."
        }
        dao.upsertLedger(
            ledger.copy(
                totalDueAdded = safeDue,
                totalPaid = safePaid,
                updatedAtMillis = nowMillis
            )
        )
    }

    private suspend fun markPendingBackupIfConnectedLocked() {
        val current = dao.getProfileOnce() ?: return
        if (current.googleEmail.isNotBlank() && !current.hasPendingBackup) {
            dao.setPendingBackup(true)
        }
    }

    // -------------------- Google Drive Auto-Backup & Restore --------------------

    private fun onLocalDataChanged() {
        dataVersion.incrementAndGet()
        scheduleAutoBackup()
    }

    private fun scheduleAutoBackup() {
        debounceBackupJob?.cancel()
        debounceBackupJob = backupScope.launch {
            delay(AUTO_BACKUP_DEBOUNCE_MS)
            val profile = dao.getProfileOnce() ?: return@launch
            if (profile.googleEmail.isBlank()) return@launch
            backupToDrive(accessTokenOverride = null, accountEmail = profile.googleEmail)
        }
    }

    /**
     * Automatically retries a pending backup when the app opens or returns to the foreground.
     */
    fun flushPendingBackupIfNeeded() {
        backupScope.launch {
            val profile = dao.getProfileOnce() ?: return@launch
            if (profile.googleEmail.isNotBlank() && profile.hasPendingBackup) {
                backupToDrive(accessTokenOverride = null, accountEmail = profile.googleEmail)
            }
        }
    }

    suspend fun saveConnectedGoogleAccount(
        email: String,
        name: String,
        photoUrl: String?
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val current = dao.getProfileOnce() ?: ProfileEntity()
            dao.upsertProfile(
                current.copy(
                    googleEmail = email.trim(),
                    googleName = name.trim(),
                    googlePhotoUrl = photoUrl?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    suspend fun disconnectGoogleAccount() = withContext(Dispatchers.IO) {
        debounceBackupJob?.cancel()
        dao.clearGoogleAccount()
        _backupState.value = BackupState.Idle
    }

    suspend fun hasLocalData(): Boolean = withContext(Dispatchers.IO) {
        dao.getAllLedgers().isNotEmpty()
    }

    /**
     * Checks Google Drive `appDataFolder` for an existing backup file and returns its summary.
     */
    suspend fun fetchDriveBackupSummary(
        accessTokenOverride: String? = null
    ): Result<DriveBackupSummary?> = withContext(Dispatchers.IO) {
        try {
            val profile = dao.getProfileOnce()
            val token = accessTokenOverride ?: when (
                val auth = GoogleDriveAuthHelper.authorize(
                    context = context,
                    accountEmail = profile?.googleEmail?.takeIf { it.isNotBlank() }
                )
            ) {
                is DriveAuthOutcome.Authorized -> auth.accessToken
                is DriveAuthOutcome.NeedsUserConsent -> {
                    _backupState.value = BackupState.NeedsReconnect("Reconnect Google Drive to continue.")
                    return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to check backup."))
                }
                is DriveAuthOutcome.Error -> {
                    return@withContext Result.failure(IllegalStateException(auth.message))
                }
            }

            val meta = driveClient.findBackupFile(token) ?: return@withContext Result.success(null)
            val rawJson = driveClient.downloadBackup(token, meta.id)
            val payload = BackupSerializer.deserialize(rawJson)
            Result.success(
                DriveBackupSummary(
                    fileId = meta.id,
                    updatedAtMillis = payload.updatedAtMillis,
                    ledgerCount = payload.ledgers.size,
                    entryCount = payload.entries.size,
                    rawJson = rawJson
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: DriveHttpException) {
            if (e.statusCode == 401 || e.statusCode == 403) {
                _backupState.value = BackupState.NeedsReconnect("Google Drive session expired. Tap Reconnect.")
            }
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to inspect Drive backup", e)
            Result.failure(e)
        }
    }

    /**
     * Restores local Room database atomically from a downloaded Drive backup JSON.
     */
    suspend fun restoreFromBackupJson(rawJson: String): Result<Unit> = backupMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                _backupState.value = BackupState.Restoring
                val payload = BackupSerializer.deserialize(rawJson)
                val now = System.currentTimeMillis()
                database.withTransaction {
                    dao.deleteAllEntries()
                    dao.deleteAllLedgers()
                    if (payload.ledgers.isNotEmpty()) {
                        dao.upsertLedgers(payload.ledgers)
                    }
                    if (payload.entries.isNotEmpty()) {
                        dao.upsertEntries(payload.entries)
                    }

                    val existingProfile = dao.getProfileOnce() ?: ProfileEntity()
                    dao.upsertProfile(
                        existingProfile.copy(
                            displayName = payload.profile.displayName,
                            bio = payload.profile.bio,
                            themeMode = payload.profile.themeMode,
                            sortOrder = payload.profile.sortOrder,
                            compactCards = payload.profile.compactCards,
                            lastSyncedMillis = if (payload.updatedAtMillis > 0L) payload.updatedAtMillis else now,
                            hasPendingBackup = false
                        )
                    )
                }
                val restoredTime = if (payload.updatedAtMillis > 0L) payload.updatedAtMillis else now
                _backupState.value = BackupState.Success(restoredTime)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to restore backup", e)
                _backupState.value = BackupState.Error(e.localizedMessage ?: "Restore failed")
                Result.failure(e)
            }
        }
    }

    /**
     * Uploads a fresh JSON snapshot of Room data to Google Drive `appDataFolder`.
     * Uses `dataVersion` so edits made during an in-flight upload stay marked pending and retry automatically.
     */
    suspend fun backupToDrive(
        accessTokenOverride: String? = null,
        accountEmail: String? = null
    ): Result<Long> = backupMutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                val profile = dao.getProfileOnce() ?: ProfileEntity()
                val targetEmail = accountEmail ?: profile.googleEmail
                if (targetEmail.isBlank() && accessTokenOverride.isNullOrBlank()) {
                    return@withContext Result.failure(IllegalStateException("Connect Google Drive to back up."))
                }

                _backupState.value = BackupState.BackingUp

                val token = accessTokenOverride ?: when (
                    val auth = GoogleDriveAuthHelper.authorize(
                        context = context,
                        accountEmail = targetEmail.takeIf { it.isNotBlank() }
                    )
                ) {
                    is DriveAuthOutcome.Authorized -> auth.accessToken
                    is DriveAuthOutcome.NeedsUserConsent -> {
                        dao.setPendingBackup(true)
                        _backupState.value = BackupState.NeedsReconnect("Reconnect Google Drive to resume auto-backup.")
                        return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to resume auto-backup."))
                    }
                    is DriveAuthOutcome.Error -> {
                        dao.setPendingBackup(true)
                        _backupState.value = BackupState.Error(auth.message)
                        return@withContext Result.failure(IllegalStateException(auth.message))
                    }
                }

                val versionBeforeSnapshot = dataVersion.get()
                val now = System.currentTimeMillis()
                val (snapshotProfile, snapshotLedgers, snapshotEntries) = database.withTransaction {
                    Triple(dao.getProfileOnce(), dao.getAllLedgers(), dao.getAllEntries())
                }
                val jsonPayload = BackupSerializer.serialize(
                    profile = snapshotProfile,
                    ledgers = snapshotLedgers,
                    entries = snapshotEntries,
                    updatedAtMillis = now
                )

                val existingFile = driveClient.findBackupFile(token)
                driveClient.uploadBackup(
                    accessToken = token,
                    jsonContent = jsonPayload,
                    existingFileId = existingFile?.id
                )

                val changedDuringUpload = dataVersion.get() != versionBeforeSnapshot
                dao.updateBackupTimestamp(
                    syncedAtMillis = now,
                    pending = changedDuringUpload
                )
                _backupState.value = BackupState.Success(now)

                if (changedDuringUpload) {
                    scheduleAutoBackup()
                }
                Result.success(now)
            } catch (e: CancellationException) {
                throw e
            } catch (e: DriveHttpException) {
                dao.setPendingBackup(true)
                if (e.statusCode == 401 || e.statusCode == 403) {
                    _backupState.value = BackupState.NeedsReconnect("Google Drive session expired. Tap Reconnect.")
                } else {
                    _backupState.value = BackupState.Error(e.message)
                }
                Result.failure(e)
            } catch (e: Exception) {
                dao.setPendingBackup(true)
                Log.e(TAG, "Auto-backup paused", e)
                _backupState.value = BackupState.Error(e.localizedMessage ?: "No internet — backup queued")
                Result.failure(e)
            }
        }
    }
}
