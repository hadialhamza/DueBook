package com.duebook.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.duebook.app.model.BDT_SYMBOL
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.model.UserProfile

/**
 * Normalized ledger account table.
 * Aggregate totals (`totalDueAddedPaisa`, `totalPaidPaisa`) are intentionally NOT stored here;
 * they are computed live from `ledger_entries` via SQL aggregation (single source of truth).
 */
@Entity(tableName = "ledgers")
data class LedgerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: LedgerCategory,
    val phone: String? = null,
    val address: String? = null,
    val note: String? = null,
    val openingDuePaisa: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Room query projection combining a [LedgerEntity] with exact SQL-aggregated entry totals.
 */
data class LedgerWithTotals(
    @Embedded val ledger: LedgerEntity,
    val totalDueAddedPaisa: Long,
    val totalPaidPaisa: Long
) {
    fun toDomain(): Ledger = Ledger(
        id = ledger.id,
        name = ledger.name,
        category = ledger.category,
        phone = ledger.phone,
        address = ledger.address,
        note = ledger.note,
        currency = BDT_SYMBOL,
        openingDuePaisa = ledger.openingDuePaisa,
        totalDueAddedPaisa = totalDueAddedPaisa,
        totalPaidPaisa = totalPaidPaisa,
        createdAtMillis = ledger.createdAtMillis,
        updatedAtMillis = ledger.updatedAtMillis
    )
}

@Entity(
    tableName = "ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["ledgerId", "entryDateMillis", "createdAtMillis"])
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val ledgerId: String,
    val type: EntryType,
    val amountPaisa: Long,
    val expression: String? = null,
    val note: String? = null,
    val entryDateMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): LedgerEntry = LedgerEntry(
        id = id,
        ledgerId = ledgerId,
        type = type,
        amountPaisa = amountPaisa,
        expression = expression,
        note = note,
        entryDateMillis = entryDateMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val bio: String = "",
    val customAvatarPath: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sortOrder: SortOrder = SortOrder.HIGHEST_DUE,
    val lastSyncedMillis: Long = 0L,
    val googleEmail: String = "",
    val googleName: String = "",
    val googlePhotoUrl: String? = null,
    val hasPendingBackup: Boolean = false
) {
    fun toDomain(): UserProfile = UserProfile(
        displayName = displayName,
        bio = bio,
        customAvatarPath = customAvatarPath,
        themeMode = themeMode,
        sortOrder = sortOrder,
        lastSyncedMillis = lastSyncedMillis,
        googleEmail = googleEmail,
        googleName = googleName,
        googlePhotoUrl = googlePhotoUrl,
        hasPendingBackup = hasPendingBackup
    )
}
