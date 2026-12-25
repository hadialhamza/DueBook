package com.duebook.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.duebook.app.model.LedgerCategory
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO using safe `@Insert`, `@Upsert` (`INSERT ... ON CONFLICT DO UPDATE`), and targeted
 * `UPDATE` statements — never `OnConflictStrategy.REPLACE` on parent tables, which would trigger
 * SQLite's `ON DELETE CASCADE` and wipe child `ledger_entries`.
 */
@Dao
interface DueBookDao {

    // -------------------- Ledgers (with live SQL-aggregated totals) --------------------

    @Query(
        """
        SELECT
            l.*,
            COALESCE(SUM(CASE WHEN e.type = 'DUE' THEN e.amountPaisa ELSE 0 END), 0) AS totalDueAddedPaisa,
            COALESCE(SUM(CASE WHEN e.type = 'PAYMENT' THEN e.amountPaisa ELSE 0 END), 0) AS totalPaidPaisa
        FROM ledgers l
        LEFT JOIN ledger_entries e ON e.ledgerId = l.id
        GROUP BY l.id
        ORDER BY l.updatedAtMillis DESC
        """
    )
    fun observeLedgersWithTotals(): Flow<List<LedgerWithTotals>>

    @Query(
        """
        SELECT
            l.*,
            COALESCE(SUM(CASE WHEN e.type = 'DUE' THEN e.amountPaisa ELSE 0 END), 0) AS totalDueAddedPaisa,
            COALESCE(SUM(CASE WHEN e.type = 'PAYMENT' THEN e.amountPaisa ELSE 0 END), 0) AS totalPaidPaisa
        FROM ledgers l
        LEFT JOIN ledger_entries e ON e.ledgerId = l.id
        WHERE l.id = :ledgerId
        GROUP BY l.id
        LIMIT 1
        """
    )
    fun observeLedgerWithTotals(ledgerId: String): Flow<LedgerWithTotals?>

    @Query(
        """
        SELECT
            l.*,
            COALESCE(SUM(CASE WHEN e.type = 'DUE' THEN e.amountPaisa ELSE 0 END), 0) AS totalDueAddedPaisa,
            COALESCE(SUM(CASE WHEN e.type = 'PAYMENT' THEN e.amountPaisa ELSE 0 END), 0) AS totalPaidPaisa
        FROM ledgers l
        LEFT JOIN ledger_entries e ON e.ledgerId = l.id
        WHERE l.id = :ledgerId
        GROUP BY l.id
        LIMIT 1
        """
    )
    suspend fun getLedgerWithTotals(ledgerId: String): LedgerWithTotals?

    @Query("SELECT * FROM ledgers WHERE id = :ledgerId LIMIT 1")
    suspend fun getLedgerById(ledgerId: String): LedgerEntity?

    @Query("SELECT * FROM ledgers ORDER BY createdAtMillis ASC")
    suspend fun getAllLedgers(): List<LedgerEntity>

    @Insert
    suspend fun insertLedger(entity: LedgerEntity)

    @Upsert
    suspend fun upsertLedgers(entities: List<LedgerEntity>)

    @Query(
        """
        UPDATE ledgers
        SET name = :name,
            category = :category,
            phone = :phone,
            address = :address,
            note = :note,
            openingDuePaisa = :openingDuePaisa,
            updatedAtMillis = :updatedAtMillis
        WHERE id = :ledgerId
        """
    )
    suspend fun updateLedgerDetails(
        ledgerId: String,
        name: String,
        category: LedgerCategory,
        phone: String?,
        address: String?,
        note: String?,
        openingDuePaisa: Long,
        updatedAtMillis: Long
    ): Int

    @Query("UPDATE ledgers SET updatedAtMillis = :updatedAtMillis WHERE id = :ledgerId")
    suspend fun touchLedger(ledgerId: String, updatedAtMillis: Long)

    @Query("DELETE FROM ledgers WHERE id = :ledgerId")
    suspend fun deleteLedger(ledgerId: String): Int

    @Query("DELETE FROM ledgers")
    suspend fun deleteAllLedgers()

    // -------------------- Entries --------------------

    @Query(
        """
        SELECT * FROM ledger_entries
        WHERE ledgerId = :ledgerId
        ORDER BY entryDateMillis DESC, createdAtMillis DESC
        """
    )
    fun observeEntries(ledgerId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE ledgerId = :ledgerId ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    suspend fun getEntriesForLedger(ledgerId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries ORDER BY entryDateMillis ASC, createdAtMillis ASC")
    suspend fun getAllEntries(): List<LedgerEntryEntity>

    @Upsert
    suspend fun upsertEntry(entity: LedgerEntryEntity)

    @Upsert
    suspend fun upsertEntries(entities: List<LedgerEntryEntity>)

    @Query("DELETE FROM ledger_entries WHERE id = :entryId AND ledgerId = :ledgerId")
    suspend fun deleteEntry(ledgerId: String, entryId: String): Int

    @Query("DELETE FROM ledger_entries")
    suspend fun deleteAllEntries()

    // -------------------- Profile & Backup Metadata --------------------

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): ProfileEntity?

    @Upsert
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("UPDATE profile SET hasPendingBackup = :pending WHERE id = 1")
    suspend fun setPendingBackup(pending: Boolean)

    @Query("UPDATE profile SET lastSyncedMillis = :syncedAtMillis, hasPendingBackup = :pending WHERE id = 1")
    suspend fun updateBackupTimestamp(syncedAtMillis: Long, pending: Boolean)

    @Query("UPDATE profile SET googleEmail = :email, googleName = :name, googlePhotoUrl = :photoUrl WHERE id = 1")
    suspend fun updateGoogleAccount(email: String, name: String, photoUrl: String?)

    @Query("UPDATE profile SET googleEmail = '', googleName = '', googlePhotoUrl = NULL, lastSyncedMillis = 0, hasPendingBackup = 0 WHERE id = 1")
    suspend fun clearGoogleAccount()
}
