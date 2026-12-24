package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.example.data.local.DueBookDatabase
import com.example.data.local.LedgerEntity
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.ProfileEntity
import com.example.model.BDT_SYMBOL
import com.example.model.EntryType
import com.example.model.Ledger
import com.example.model.LedgerCategory
import com.example.model.LedgerEntry
import com.example.model.RemoteLedger
import com.example.model.RemoteLedgerEntry
import com.example.model.SortOrder
import com.example.model.SyncState
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.util.ExpressionEvaluator.roundToCents
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * Local-first repository backed by Room SQLite.
 * All UI reads and writes execute instantly against local storage.
 * When signed in with Google, pending changes push in the background after a short debounce
 * without querying the cloud database on every action.
 */
class DueBookRepository(
    private val context: Context,
    private val database: DueBookDatabase,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val dao = database.dueBookDao()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private var debounceSyncJob: Job? = null

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    companion object {
        const val MAX_NAME_LENGTH = 60
        const val MAX_PHONE_LENGTH = 25
        const val MAX_ADDRESS_LENGTH = 120
        const val MAX_NOTE_LENGTH = 200
        const val MAX_EXPRESSION_LENGTH = 120
        const val MAX_SINGLE_AMOUNT = 100_000_000.0
        const val MAX_TOTAL_AMOUNT = 1_000_000_000.0
        const val MAX_DATE_MILLIS = 4_102_444_800_000L
        private const val DEBOUNCE_SYNC_MS = 3500L
        private const val TAG = "DueBookRepo"

        @Volatile
        private var INSTANCE: DueBookRepository? = null

        fun getInstance(context: Context, databaseId: String): DueBookRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DueBookRepository(
                    context = context.applicationContext,
                    database = DueBookDatabase.getInstance(context.applicationContext),
                    db = FirebaseFirestore.getInstance(databaseId)
                ).also { INSTANCE = it }
            }
        }
    }

    private fun newLocalId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun ledgersCol(uid: String) = userDoc(uid).collection("ledgers")
    private fun ledgerDoc(uid: String, ledgerId: String) = ledgersCol(uid).document(ledgerId)
    private fun entriesCol(uid: String, ledgerId: String) = ledgerDoc(uid, ledgerId).collection("entries")

    // -------------------- Reactive Local Flows (Room) --------------------

    fun observeProfile(): Flow<UserProfile> = dao.observeProfile().map { entity ->
        entity?.toDomain() ?: UserProfile()
    }

    fun observeLedgers(): Flow<List<Ledger>> = dao.observeActiveLedgers().map { list ->
        list.map { it.toDomain() }
    }

    fun observeLedger(ledgerId: String): Flow<Ledger?> = dao.observeLedger(ledgerId).map { entity ->
        entity?.toDomain()
    }

    fun observeEntries(ledgerId: String): Flow<List<LedgerEntry>> =
        dao.observeActiveEntries(ledgerId).map { list -> list.map { it.toDomain() } }

    // -------------------- Profile & Customization (Local) --------------------

    suspend fun updateProfile(
        displayName: String? = null,
        bio: String? = null,
        themeMode: ThemeMode? = null,
        sortOrder: SortOrder? = null,
        compactCards: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val current = dao.getProfileOnce() ?: ProfileEntity()
        val updated = current.copy(
            displayName = displayName?.trim()?.take(50) ?: current.displayName,
            bio = bio?.trim()?.take(100) ?: current.bio,
            themeMode = themeMode?.name ?: current.themeMode,
            sortOrder = sortOrder?.name ?: current.sortOrder,
            compactCards = compactCards ?: current.compactCards
        )
        dao.upsertProfile(updated)
    }

    suspend fun saveCustomAvatar(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, "profile_avatar.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))

            val current = dao.getProfileOnce() ?: ProfileEntity()
            dao.upsertProfile(current.copy(customAvatarPath = destFile.absolutePath))
            Result.success(destFile.absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save custom avatar", e)
            Result.failure(e)
        }
    }

    suspend fun clearCustomAvatar() = withContext(Dispatchers.IO) {
        val destFile = File(context.filesDir, "profile_avatar.jpg")
        if (destFile.exists()) destFile.delete()
        val current = dao.getProfileOnce() ?: ProfileEntity()
        dao.upsertProfile(current.copy(customAvatarPath = null))
    }

    // -------------------- Local-First Ledger Mutations --------------------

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
                    updatedAtMillis = now,
                    isDirty = true,
                    isDeleted = false,
                    existsInCloud = false
                )
            )
            scheduleBackgroundPush()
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
            val existing = dao.getLedgerById(ledgerId)
                ?: return@withContext Result.failure(IllegalStateException("Account not found."))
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

            dao.upsertLedger(
                existing.copy(
                    name = trimmedName,
                    category = category.name,
                    phone = trimmedPhone,
                    address = trimmedAddress,
                    note = trimmedNote,
                    openingDue = safeOpening,
                    updatedAtMillis = System.currentTimeMillis(),
                    isDirty = true
                )
            )
            scheduleBackgroundPush()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLedger(ledgerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getLedgerById(ledgerId) ?: return@withContext Result.success(Unit)
            val now = System.currentTimeMillis()
            database.withTransaction {
                if (existing.existsInCloud && auth.currentUser != null) {
                    dao.softDeleteEntriesForLedger(ledgerId, now)
                    dao.upsertLedger(
                        existing.copy(
                            isDeleted = true,
                            isDirty = true,
                            updatedAtMillis = now
                        )
                    )
                } else {
                    dao.hardDeleteLedger(ledgerId)
                }
            }
            if (existing.existsInCloud) scheduleBackgroundPush()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------- Local-First Entry Mutations --------------------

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

                val entry = LedgerEntryEntity(
                    id = newLocalId(),
                    ledgerId = ledgerId,
                    type = type.name,
                    amount = safeAmount,
                    expression = safeExpr,
                    note = safeNote,
                    entryDateMillis = safeDate,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    isDirty = true,
                    isDeleted = false,
                    existsInCloud = false
                )
                dao.upsertEntry(entry)
                recalculateAndSaveLedgerTotals(parent, now)
            }
            scheduleBackgroundPush()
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
                        updatedAtMillis = now,
                        isDirty = true
                    )
                )
                recalculateAndSaveLedgerTotals(parent, now)
            }
            scheduleBackgroundPush()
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
                val existing = dao.getEntryById(entryId) ?: return@withTransaction

                if (existing.existsInCloud && auth.currentUser != null) {
                    dao.upsertEntry(
                        existing.copy(
                            isDeleted = true,
                            isDirty = true,
                            updatedAtMillis = now
                        )
                    )
                } else {
                    dao.hardDeleteEntry(entryId)
                }
                recalculateAndSaveLedgerTotals(parent, now)
            }
            scheduleBackgroundPush()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recalculateAndSaveLedgerTotals(ledger: LedgerEntity, nowMillis: Long) {
        val activeEntries = dao.getActiveEntriesForLedger(ledger.id)
        var dueAdded = 0.0
        var paid = 0.0
        for (item in activeEntries) {
            if (item.type == EntryType.DUE.name) dueAdded += item.amount else paid += item.amount
        }
        dao.upsertLedger(
            ledger.copy(
                totalDueAdded = max(0.0, roundToCents(dueAdded)).coerceAtMost(MAX_TOTAL_AMOUNT),
                totalPaid = max(0.0, roundToCents(paid)).coerceAtMost(MAX_TOTAL_AMOUNT),
                updatedAtMillis = nowMillis,
                isDirty = true
            )
        )
    }

    // -------------------- Background Cloud Sync (Optional Google Account) --------------------

    /**
     * Debounces rapid local edits so only one background push executes after final changes.
     * Does nothing when signed out.
     */
    private fun scheduleBackgroundPush() {
        if (auth.currentUser == null) return
        debounceSyncJob?.cancel()
        debounceSyncJob = syncScope.launch {
            delay(DEBOUNCE_SYNC_MS)
            pushPendingChanges()
        }
    }

    /**
     * Pushes ONLY locally modified/deleted records to Firestore without reading/querying collections.
     */
    suspend fun pushPendingChanges(): Result<Unit> = syncMutex.withLock {
        val uid = auth.currentUser?.uid ?: return@withLock Result.success(Unit)
        return@withLock withContext(Dispatchers.IO) {
            try {
                _syncState.value = SyncState.Syncing
                pushDirtyLedgers(uid)
                pushDirtyEntries(uid)

                val now = System.currentTimeMillis()
                val profile = dao.getProfileOnce() ?: ProfileEntity()
                dao.upsertProfile(profile.copy(lastSyncedMillis = now))
                _syncState.value = SyncState.Success(now)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users/$uid")
                _syncState.value = SyncState.Error(e.localizedMessage ?: "Sync paused")
                Result.failure(e)
            }
        }
    }

    /**
     * Full pull + merge + push executed only on Google Sign-In or manual "Sync Now" tap.
     */
    suspend fun fullSyncNow(): Result<Unit> = syncMutex.withLock {
        val uid = auth.currentUser?.uid
            ?: return@withLock Result.failure(IllegalStateException("Sign in with Google to sync."))
        return@withLock withContext(Dispatchers.IO) {
            try {
                _syncState.value = SyncState.Syncing

                // 1. Push any local changes first so newer local edits aren't overwritten
                pushDirtyLedgers(uid)
                pushDirtyEntries(uid)

                // 2. Pull remote ledgers and merge non-dirty rows into Room
                val remoteLedgersSnap = ledgersCol(uid).get().await()
                val remoteLedgers = remoteLedgersSnap.toObjects(
                    RemoteLedger::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )

                val localLedgersMap = dao.getAllLedgersIncludingDeleted().associateBy { it.id }

                for (remote in remoteLedgers) {
                    val local = localLedgersMap[remote.id]
                    if (local != null && (local.isDirty || local.isDeleted)) {
                        continue
                    }
                    val remoteUpdatedMillis = (remote.updatedAt?.seconds ?: 0L) * 1000L
                    val remoteCreatedMillis = (remote.createdAt?.seconds ?: 0L) * 1000L

                    dao.upsertLedger(
                        LedgerEntity(
                            id = remote.id,
                            name = remote.name,
                            category = remote.category,
                            phone = remote.phone,
                            address = remote.address,
                            note = remote.note,
                            openingDue = remote.openingDue,
                            totalDueAdded = remote.totalDueAdded,
                            totalPaid = remote.totalPaid,
                            createdAtMillis = if (remoteCreatedMillis > 0L) remoteCreatedMillis else System.currentTimeMillis(),
                            updatedAtMillis = if (remoteUpdatedMillis > 0L) remoteUpdatedMillis else System.currentTimeMillis(),
                            isDirty = false,
                            isDeleted = false,
                            existsInCloud = true
                        )
                    )

                    // Pull entries for this ledger once
                    val remoteEntriesSnap = entriesCol(uid, remote.id).get().await()
                    val remoteEntries = remoteEntriesSnap.toObjects(
                        RemoteLedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val localEntriesMap = dao.getActiveEntriesForLedger(remote.id).associateBy { it.id }

                    for (entry in remoteEntries) {
                        val existingEntry = localEntriesMap[entry.id]
                        if (existingEntry != null && existingEntry.isDirty) continue
                        val entryCreated = (entry.createdAt?.seconds ?: 0L) * 1000L
                        val entryUpdated = (entry.updatedAt?.seconds ?: 0L) * 1000L
                        dao.upsertEntry(
                            LedgerEntryEntity(
                                id = entry.id,
                                ledgerId = remote.id,
                                type = entry.type,
                                amount = entry.amount,
                                expression = entry.expression,
                                note = entry.note,
                                entryDateMillis = entry.entryDateMillis,
                                createdAtMillis = if (entryCreated > 0L) entryCreated else System.currentTimeMillis(),
                                updatedAtMillis = if (entryUpdated > 0L) entryUpdated else System.currentTimeMillis(),
                                isDirty = false,
                                isDeleted = false,
                                existsInCloud = true
                            )
                        )
                    }
                }

                val now = System.currentTimeMillis()
                val profile = dao.getProfileOnce() ?: ProfileEntity()
                dao.upsertProfile(profile.copy(lastSyncedMillis = now))
                _syncState.value = SyncState.Success(now)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "users/$uid/ledgers")
                _syncState.value = SyncState.Error(e.localizedMessage ?: "Sync failed")
                Result.failure(e)
            }
        }
    }

    private suspend fun pushDirtyLedgers(uid: String) {
        val dirtyLedgers = dao.getDirtyLedgers()
        for (ledger in dirtyLedgers) {
            val docRef = ledgerDoc(uid, ledger.id)
            if (ledger.isDeleted) {
                if (ledger.existsInCloud) {
                    val entriesSnap = entriesCol(uid, ledger.id).get().await()
                    entriesSnap.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                    docRef.delete().await()
                }
                dao.hardDeleteLedger(ledger.id)
            } else if (!ledger.existsInCloud) {
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to ledger.name,
                    "category" to ledger.category,
                    "currency" to BDT_SYMBOL,
                    "phone" to ledger.phone?.takeIf { it.isNotBlank() },
                    "address" to ledger.address?.takeIf { it.isNotBlank() },
                    "note" to ledger.note?.takeIf { it.isNotBlank() },
                    "openingDue" to roundToCents(ledger.openingDue),
                    "totalDueAdded" to roundToCents(ledger.totalDueAdded),
                    "totalPaid" to roundToCents(ledger.totalPaid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                dao.upsertLedger(ledger.copy(isDirty = false, existsInCloud = true))
            } else {
                val updates = mapOf<String, Any>(
                    "name" to ledger.name,
                    "category" to ledger.category,
                    "currency" to BDT_SYMBOL,
                    "phone" to (ledger.phone?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                    "address" to (ledger.address?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                    "note" to (ledger.note?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                    "openingDue" to roundToCents(ledger.openingDue),
                    "totalDueAdded" to roundToCents(ledger.totalDueAdded),
                    "totalPaid" to roundToCents(ledger.totalPaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
                dao.upsertLedger(ledger.copy(isDirty = false))
            }
        }
    }

    private suspend fun pushDirtyEntries(uid: String) {
        val dirtyEntries = dao.getDirtyEntries()
        for (entry in dirtyEntries) {
            val entryRef = entriesCol(uid, entry.ledgerId).document(entry.id)
            if (entry.isDeleted) {
                if (entry.existsInCloud) {
                    entryRef.delete().await()
                }
                dao.hardDeleteEntry(entry.id)
            } else if (!entry.existsInCloud) {
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "ledgerId" to entry.ledgerId,
                    "type" to entry.type,
                    "amount" to roundToCents(entry.amount),
                    "expression" to entry.expression?.takeIf { it.isNotBlank() },
                    "note" to entry.note?.takeIf { it.isNotBlank() },
                    "entryDateMillis" to entry.entryDateMillis.coerceIn(1L, MAX_DATE_MILLIS),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                entryRef.set(payload).await()
                dao.upsertEntry(entry.copy(isDirty = false, existsInCloud = true))
            } else {
                val updates = mapOf<String, Any>(
                    "type" to entry.type,
                    "amount" to roundToCents(entry.amount),
                    "expression" to (entry.expression?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                    "note" to (entry.note?.takeIf { it.isNotBlank() } ?: FieldValue.delete()),
                    "entryDateMillis" to entry.entryDateMillis.coerceIn(1L, MAX_DATE_MILLIS),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                entryRef.update(updates).await()
                dao.upsertEntry(entry.copy(isDirty = false))
            }
        }
    }

    fun triggerBackgroundFullSync() {
        if (auth.currentUser == null) return
        syncScope.launch { fullSyncNow() }
    }
}
