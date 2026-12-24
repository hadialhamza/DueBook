package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val SUPPORTED_CURRENCIES: List<Pair<String, String>> = listOf(
    "৳" to "BDT (৳)",
    "$" to "USD ($)",
    "₹" to "INR (₹)",
    "€" to "EUR (€)",
    "£" to "GBP (£)"
)

const val DEFAULT_CURRENCY = "৳"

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
    HAS_DUE("Has Due"),
    SETTLED("Settled")
}

enum class EntryFilter(val label: String) {
    ALL("All"),
    DUE("Due"),
    PAYMENT("Payments")
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val defaultCurrency: String = DEFAULT_CURRENCY,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ledger(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = LedgerCategory.SHOP.name,
    val phone: String? = null,
    val note: String? = null,
    val currency: String = DEFAULT_CURRENCY,
    val openingDue: Double = 0.0,
    val totalDueAdded: Double = 0.0,
    val totalPaid: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: LedgerCategory
        get() = LedgerCategory.fromRaw(category)

    val currentBalance: Double
        get() = openingDue + totalDueAdded - totalPaid
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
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
) {
    val entryTypeEnum: EntryType
        get() = EntryType.fromRaw(type)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
