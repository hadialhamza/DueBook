package com.duebook.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.duebook.app.model.BDT_SYMBOL
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.model.UserProfile

@Entity(tableName = "ledgers")
data class LedgerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val phone: String? = null,
    val address: String? = null,
    val note: String? = null,
    val openingDue: Double = 0.0,
    val totalDueAdded: Double = 0.0,
    val totalPaid: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): Ledger = Ledger(
        id = id,
        name = name,
        category = category,
        phone = phone,
        address = address,
        note = note,
        currency = BDT_SYMBOL,
        openingDue = openingDue,
        totalDueAdded = totalDueAdded,
        totalPaid = totalPaid,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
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
    indices = [Index(value = ["ledgerId"])]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val ledgerId: String,
    val type: String,
    val amount: Double,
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
        amount = amount,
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
    val themeMode: String = ThemeMode.SYSTEM.name,
    val sortOrder: String = SortOrder.HIGHEST_DUE.name,
    val compactCards: Boolean = false,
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
        themeMode = ThemeMode.fromRaw(themeMode),
        sortOrder = SortOrder.fromRaw(sortOrder),
        compactCards = compactCards,
        lastSyncedMillis = lastSyncedMillis,
        googleEmail = googleEmail,
        googleName = googleName,
        googlePhotoUrl = googlePhotoUrl,
        hasPendingBackup = hasPendingBackup
    )
}
