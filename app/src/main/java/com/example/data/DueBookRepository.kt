package com.example.data

import com.example.model.DEFAULT_CURRENCY
import com.example.model.EntryType
import com.example.model.Ledger
import com.example.model.LedgerCategory
import com.example.model.LedgerEntry
import com.example.model.SUPPORTED_CURRENCIES
import com.example.model.UserSettings
import com.example.util.ExpressionEvaluator.roundToCents
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

/**
 * Cloud-only Firestore repository backed by MemoryCacheSettings so zero user data
 * is persisted on local device disk.
 */
class DueBookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val MAX_NAME_LENGTH = 60
        const val MAX_PHONE_LENGTH = 25
        const val MAX_NOTE_LENGTH = 200
        const val MAX_EXPRESSION_LENGTH = 120
        const val MAX_SINGLE_AMOUNT = 100_000_000.0
        const val MAX_TOTAL_AMOUNT = 1_000_000_000.0
        const val MAX_DATE_MILLIS = 4_102_444_800_000L

        private val validCurrencySet = SUPPORTED_CURRENCIES.map { it.first }.toSet()

        @Volatile
        private var configuredDb: FirebaseFirestore? = null

        /**
         * Returns the provisioned named Firestore instance configured with MemoryCacheSettings
         * (no persistent local disk cache).
         */
        fun getCloudOnlyFirestore(databaseId: String): FirebaseFirestore {
            configuredDb?.let { return it }
            synchronized(this) {
                configuredDb?.let { return it }
                val instance = FirebaseFirestore.getInstance(databaseId)
                try {
                    instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                        .build()
                } catch (_: IllegalStateException) {
                    // Already started in this process; retain existing settings
                }
                configuredDb = instance
                return instance
            }
        }
    }

    private fun requireMatchingUid(expectedUid: String): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        if (currentUid != expectedUid) {
            throw IllegalStateException("Signed-in account changed. Please try again.")
        }
        return currentUid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun ledgersCol(uid: String) = userDoc(uid).collection("ledgers")
    private fun ledgerDoc(uid: String, ledgerId: String) = ledgersCol(uid).document(ledgerId)
    private fun entriesCol(uid: String, ledgerId: String) = ledgerDoc(uid, ledgerId).collection("entries")

    fun observeUserSettings(userId: String): Flow<UserSettings> {
        val path = "users/$userId"
        return userDoc(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserSettings(userId = userId, defaultCurrency = DEFAULT_CURRENCY)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun updateDefaultCurrency(userId: String, currency: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchingUid(userId)
            require(currency in validCurrencySet) { "Unsupported currency selected." }
            val ref = userDoc(uid)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    tx.update(
                        ref,
                        mapOf(
                            "defaultCurrency" to currency,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "defaultCurrency" to currency,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLedgers(userId: String): Flow<List<Ledger>> {
        val path = "users/$userId/ledgers"
        return ledgersCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Ledger::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Ledger> { it.currentBalance > 0.004 }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                            .thenBy { it.name.lowercase() }
                    )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeLedger(userId: String, ledgerId: String): Flow<Ledger?> {
        val path = "users/$userId/ledgers/$ledgerId"
        return ledgerDoc(userId, ledgerId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(Ledger::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeEntries(userId: String, ledgerId: String): Flow<List<LedgerEntry>> {
        val path = "users/$userId/ledgers/$ledgerId/entries"
        return entriesCol(userId, ledgerId)
            .orderBy("entryDateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<LedgerEntry> { it.entryDateMillis }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                            .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
                    )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun createLedger(
        userId: String,
        name: String,
        category: LedgerCategory,
        currency: String,
        openingDue: Double,
        phone: String?,
        note: String?
    ): Result<String> {
        var docPath = "users/$userId/ledgers"
        return try {
            val uid = requireMatchingUid(userId)
            val trimmedName = name.trim()
            val trimmedPhone = phone?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeOpening = roundToCents(openingDue)

            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Account name must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(currency in validCurrencySet) { "Unsupported currency." }
            require(safeOpening in 0.0..MAX_SINGLE_AMOUNT) { "Previous due must be a valid non-negative amount." }
            if (trimmedPhone != null) require(trimmedPhone.length <= MAX_PHONE_LENGTH) { "Phone is too long." }
            if (trimmedNote != null) require(trimmedNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val docRef = ledgersCol(uid).document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "name" to trimmedName,
                "category" to category.name,
                "currency" to currency,
                "phone" to trimmedPhone,
                "note" to trimmedNote,
                "openingDue" to safeOpening,
                "totalDueAdded" to 0.0,
                "totalPaid" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLedger(
        userId: String,
        ledgerId: String,
        name: String,
        category: LedgerCategory,
        currency: String,
        openingDue: Double,
        phone: String?,
        note: String?
    ): Result<Unit> {
        val docPath = "users/$userId/ledgers/$ledgerId"
        return try {
            val uid = requireMatchingUid(userId)
            require(ledgerId.isNotBlank()) { "Ledger ID is missing." }
            val trimmedName = name.trim()
            val trimmedPhone = phone?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeOpening = roundToCents(openingDue)

            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Account name must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(currency in validCurrencySet) { "Unsupported currency." }
            require(safeOpening in 0.0..MAX_SINGLE_AMOUNT) { "Previous due must be a valid non-negative amount." }
            if (trimmedPhone != null) require(trimmedPhone.length <= MAX_PHONE_LENGTH) { "Phone is too long." }
            if (trimmedNote != null) require(trimmedNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val updates = mapOf<String, Any>(
                "name" to trimmedName,
                "category" to category.name,
                "currency" to currency,
                "openingDue" to safeOpening,
                "phone" to (trimmedPhone ?: FieldValue.delete()),
                "note" to (trimmedNote ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ledgerDoc(uid, ledgerId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLedger(userId: String, ledgerId: String): Result<Unit> {
        val docPath = "users/$userId/ledgers/$ledgerId"
        return try {
            val uid = requireMatchingUid(userId)
            require(ledgerId.isNotBlank()) { "Ledger ID is missing." }

            // Delete child entries first in batches of 400 to avoid orphaned subcollection documents
            val entriesSnapshot = entriesCol(uid, ledgerId).get().await()
            val chunks = entriesSnapshot.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            ledgerDoc(uid, ledgerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addEntry(
        userId: String,
        ledgerId: String,
        type: EntryType,
        amount: Double,
        expression: String?,
        note: String?,
        entryDateMillis: Long
    ): Result<Unit> {
        val path = "users/$userId/ledgers/$ledgerId/entries"
        return try {
            val uid = requireMatchingUid(userId)
            require(ledgerId.isNotBlank()) { "Ledger ID is missing." }
            val safeAmount = roundToCents(amount)
            val safeExpr = expression?.trim()?.takeIf { it.isNotEmpty() }
            val safeNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val safeDate = entryDateMillis.coerceIn(1L, MAX_DATE_MILLIS)

            require(safeAmount > 0.0 && safeAmount <= MAX_SINGLE_AMOUNT) {
                "Amount must be greater than zero."
            }
            if (safeExpr != null) require(safeExpr.length <= MAX_EXPRESSION_LENGTH) { "Calculation is too long." }
            if (safeNote != null) require(safeNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val parentRef = ledgerDoc(uid, ledgerId)
            val entryRef = entriesCol(uid, ledgerId).document()

            db.runTransaction { tx ->
                val parentSnap = tx.get(parentRef)
                if (!parentSnap.exists()) {
                    throw IllegalStateException("This ledger account no longer exists.")
                }
                val currentDue = (parentSnap.get("totalDueAdded") as? Number)?.toDouble() ?: 0.0
                val currentPaid = (parentSnap.get("totalPaid") as? Number)?.toDouble() ?: 0.0

                val nextDue = if (type == EntryType.DUE) {
                    roundToCents(currentDue + safeAmount).coerceAtMost(MAX_TOTAL_AMOUNT)
                } else {
                    currentDue
                }
                val nextPaid = if (type == EntryType.PAYMENT) {
                    roundToCents(currentPaid + safeAmount).coerceAtMost(MAX_TOTAL_AMOUNT)
                } else {
                    currentPaid
                }

                val entryPayload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "ledgerId" to ledgerId,
                    "type" to type.name,
                    "amount" to safeAmount,
                    "expression" to safeExpr,
                    "note" to safeNote,
                    "entryDateMillis" to safeDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                tx.set(entryRef, entryPayload)
                tx.update(
                    parentRef,
                    mapOf(
                        "totalDueAdded" to nextDue,
                        "totalPaid" to nextPaid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEntry(
        userId: String,
        ledgerId: String,
        entryId: String,
        newType: EntryType,
        newAmount: Double,
        newExpression: String?,
        newNote: String?,
        newDateMillis: Long
    ): Result<Unit> {
        val path = "users/$userId/ledgers/$ledgerId/entries/$entryId"
        return try {
            val uid = requireMatchingUid(userId)
            require(ledgerId.isNotBlank() && entryId.isNotBlank()) { "Entry ID is missing." }
            val safeAmount = roundToCents(newAmount)
            val safeExpr = newExpression?.trim()?.takeIf { it.isNotEmpty() }
            val safeNote = newNote?.trim()?.takeIf { it.isNotEmpty() }
            val safeDate = newDateMillis.coerceIn(1L, MAX_DATE_MILLIS)

            require(safeAmount > 0.0 && safeAmount <= MAX_SINGLE_AMOUNT) {
                "Amount must be greater than zero."
            }
            if (safeExpr != null) require(safeExpr.length <= MAX_EXPRESSION_LENGTH) { "Calculation is too long." }
            if (safeNote != null) require(safeNote.length <= MAX_NOTE_LENGTH) { "Note is too long." }

            val parentRef = ledgerDoc(uid, ledgerId)
            val entryRef = entriesCol(uid, ledgerId).document(entryId)

            db.runTransaction { tx ->
                val parentSnap = tx.get(parentRef)
                val entrySnap = tx.get(entryRef)
                if (!parentSnap.exists() || !entrySnap.exists()) {
                    throw IllegalStateException("This record no longer exists.")
                }

                val oldType = EntryType.fromRaw(entrySnap.getString("type"))
                val oldAmount = (entrySnap.get("amount") as? Number)?.toDouble() ?: 0.0

                var nextDue = (parentSnap.get("totalDueAdded") as? Number)?.toDouble() ?: 0.0
                var nextPaid = (parentSnap.get("totalPaid") as? Number)?.toDouble() ?: 0.0

                if (oldType == EntryType.DUE) nextDue -= oldAmount else nextPaid -= oldAmount
                if (newType == EntryType.DUE) nextDue += safeAmount else nextPaid += safeAmount

                nextDue = max(0.0, roundToCents(nextDue)).coerceAtMost(MAX_TOTAL_AMOUNT)
                nextPaid = max(0.0, roundToCents(nextPaid)).coerceAtMost(MAX_TOTAL_AMOUNT)

                tx.update(
                    entryRef,
                    mapOf<String, Any>(
                        "type" to newType.name,
                        "amount" to safeAmount,
                        "expression" to (safeExpr ?: FieldValue.delete()),
                        "note" to (safeNote ?: FieldValue.delete()),
                        "entryDateMillis" to safeDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    parentRef,
                    mapOf(
                        "totalDueAdded" to nextDue,
                        "totalPaid" to nextPaid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(userId: String, ledgerId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/ledgers/$ledgerId/entries/$entryId"
        return try {
            val uid = requireMatchingUid(userId)
            require(ledgerId.isNotBlank() && entryId.isNotBlank()) { "Entry ID is missing." }

            val parentRef = ledgerDoc(uid, ledgerId)
            val entryRef = entriesCol(uid, ledgerId).document(entryId)

            db.runTransaction { tx ->
                val parentSnap = tx.get(parentRef)
                val entrySnap = tx.get(entryRef)
                if (!entrySnap.exists()) return@runTransaction

                if (parentSnap.exists()) {
                    val oldType = EntryType.fromRaw(entrySnap.getString("type"))
                    val oldAmount = (entrySnap.get("amount") as? Number)?.toDouble() ?: 0.0
                    var nextDue = (parentSnap.get("totalDueAdded") as? Number)?.toDouble() ?: 0.0
                    var nextPaid = (parentSnap.get("totalPaid") as? Number)?.toDouble() ?: 0.0
                    if (oldType == EntryType.DUE) nextDue -= oldAmount else nextPaid -= oldAmount
                    tx.update(
                        parentRef,
                        mapOf(
                            "totalDueAdded" to max(0.0, roundToCents(nextDue)),
                            "totalPaid" to max(0.0, roundToCents(nextPaid)),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.delete(entryRef)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
