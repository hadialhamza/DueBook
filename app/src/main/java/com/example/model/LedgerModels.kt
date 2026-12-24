package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BDT_SYMBOL = "৳"

enum class LedgerCategory(val label: String) {
    SHOP("Shop"),
    PERSON("Person"),
    PHARMACY("Pharmacy"),
    FOOD("Food"),
    UTILITY("Utility"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): LedgerCategory =
            entries.firstOrNull { it.name == raw } ?: SHOP
    }
}

enum class EntryType(val label: String) {
    DUE("Due"),
    PAYMENT("Payment");

    companion object {
        fun fromRaw(raw: String?): EntryType =
            entries.firstOrNull { it.name == raw } ?: DUE
    }
}

enum class LedgerFilter(val label: String) {
    ALL("All"),
    HAS_DUE("Due"),
    SETTLED("Paid")
}

enum class EntryFilter(val label: String) {
    ALL("All"),
    DUE("Due"),
    PAYMENT("Payments")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class SortOrder(val label: String) {
    HIGHEST_DUE("Highest Due"),
    RECENT("Recently Updated"),
    NAME_ASC("Name A–Z");

    companion object {
        fun fromRaw(raw: String?): SortOrder =
            entries.firstOrNull { it.name == raw } ?: HIGHEST_DUE
    }
}

data class UserProfile(
    val displayName: String = "",
    val bio: String = "",
    val customAvatarPath: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sortOrder: SortOrder = SortOrder.HIGHEST_DUE,
    val compactCards: Boolean = false,
    val lastSyncedMillis: Long = 0L
)

data class Ledger(
    val id: String = "",
    val name: String = "",
    val category: String = LedgerCategory.SHOP.name,
    val phone: String? = null,
    val address: String? = null,
    val note: String? = null,
    val currency: String = BDT_SYMBOL,
    val openingDue: Double = 0.0,
    val totalDueAdded: Double = 0.0,
    val totalPaid: Double = 0.0,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val isPendingSync: Boolean = false
) {
    val categoryEnum: LedgerCategory
        get() = LedgerCategory.fromRaw(category)

    val currentBalance: Double
        get() = openingDue + totalDueAdded - totalPaid
}

data class LedgerEntry(
    val id: String = "",
    val ledgerId: String = "",
    val type: String = EntryType.DUE.name,
    val amount: Double = 0.0,
    val expression: String? = null,
    val note: String? = null,
    val entryDateMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val isPendingSync: Boolean = false
) {
    val entryTypeEnum: EntryType
        get() = EntryType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class RemoteLedger(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = LedgerCategory.SHOP.name,
    val phone: String? = null,
    val address: String? = null,
    val note: String? = null,
    val currency: String = BDT_SYMBOL,
    val openingDue: Double = 0.0,
    val totalDueAdded: Double = 0.0,
    val totalPaid: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RemoteLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ledgerId: String = "",
    val type: String = EntryType.DUE.name,
    val amount: Double = 0.0,
    val expression: String? = null,
    val note: String? = null,
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Success(val syncedAtMillis: Long) : SyncState
    data class Error(val message: String) : SyncState
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
