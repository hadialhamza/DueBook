package com.duebook.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DueBookDao {

    // -------------------- Ledgers --------------------

    @Query("SELECT * FROM ledgers ORDER BY updatedAtMillis DESC")
    fun observeLedgers(): Flow<List<LedgerEntity>>

    @Query("SELECT * FROM ledgers WHERE id = :ledgerId LIMIT 1")
    fun observeLedger(ledgerId: String): Flow<LedgerEntity?>

    @Query("SELECT * FROM ledgers WHERE id = :ledgerId LIMIT 1")
    suspend fun getLedgerById(ledgerId: String): LedgerEntity?

    @Query("SELECT * FROM ledgers ORDER BY createdAtMillis ASC")
    suspend fun getAllLedgers(): List<LedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedger(entity: LedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgers(entities: List<LedgerEntity>)

    @Query("DELETE FROM ledgers WHERE id = :ledgerId")
    suspend fun deleteLedger(ledgerId: String)

    @Query("DELETE FROM ledgers")
    suspend fun deleteAllLedgers()

    // -------------------- Entries --------------------

    @Query("SELECT * FROM ledger_entries WHERE ledgerId = :ledgerId ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    fun observeEntries(ledgerId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE ledgerId = :ledgerId")
    suspend fun getEntriesForLedger(ledgerId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries ORDER BY entryDateMillis ASC, createdAtMillis ASC")
    suspend fun getAllEntries(): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entity: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entities: List<LedgerEntryEntity>)

    @Query("DELETE FROM ledger_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: String)

    @Query("DELETE FROM ledger_entries")
    suspend fun deleteAllEntries()

    // -------------------- Profile & Backup Metadata --------------------

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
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
