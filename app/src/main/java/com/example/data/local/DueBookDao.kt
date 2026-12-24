package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DueBookDao {

    @Query("SELECT * FROM ledgers WHERE isDeleted = 0 ORDER BY updatedAtMillis DESC")
    fun observeActiveLedgers(): Flow<List<LedgerEntity>>

    @Query("SELECT * FROM ledgers WHERE id = :ledgerId AND isDeleted = 0 LIMIT 1")
    fun observeLedger(ledgerId: String): Flow<LedgerEntity?>

    @Query("SELECT * FROM ledgers WHERE id = :ledgerId LIMIT 1")
    suspend fun getLedgerById(ledgerId: String): LedgerEntity?

    @Query("SELECT * FROM ledgers")
    suspend fun getAllLedgersIncludingDeleted(): List<LedgerEntity>

    @Query("SELECT * FROM ledgers WHERE isDirty = 1 OR isDeleted = 1")
    suspend fun getDirtyLedgers(): List<LedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedger(entity: LedgerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgers(entities: List<LedgerEntity>)

    @Query("DELETE FROM ledgers WHERE id = :ledgerId")
    suspend fun hardDeleteLedger(ledgerId: String)

    @Query("SELECT * FROM ledger_entries WHERE ledgerId = :ledgerId AND isDeleted = 0 ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    fun observeActiveEntries(ledgerId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE ledgerId = :ledgerId AND isDeleted = 0")
    suspend fun getActiveEntriesForLedger(ledgerId: String): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE isDirty = 1 OR isDeleted = 1")
    suspend fun getDirtyEntries(): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entity: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entities: List<LedgerEntryEntity>)

    @Query("DELETE FROM ledger_entries WHERE id = :entryId")
    suspend fun hardDeleteEntry(entryId: String)

    @Query("DELETE FROM ledger_entries WHERE ledgerId = :ledgerId AND isDeleted = 1")
    suspend fun hardDeleteTombstonedEntriesForLedger(ledgerId: String)

    @Query("UPDATE ledger_entries SET isDeleted = 1, isDirty = 1, updatedAtMillis = :nowMillis WHERE ledgerId = :ledgerId")
    suspend fun softDeleteEntriesForLedger(ledgerId: String, nowMillis: Long)

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)
}
