package com.duebook.app.model

import com.duebook.app.util.Money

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

enum class BalanceStatus {
    DUE,
    ADVANCE,
    SETTLED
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
    val lastSyncedMillis: Long = 0L,
    val googleEmail: String = "",
    val googleName: String = "",
    val googlePhotoUrl: String? = null,
    val hasPendingBackup: Boolean = false
) {
    val isGoogleConnected: Boolean
        get() = googleEmail.isNotBlank()
}

data class Ledger(
    val id: String = "",
    val name: String = "",
    val category: LedgerCategory = LedgerCategory.SHOP,
    val phone: String? = null,
    val address: String? = null,
    val note: String? = null,
    val currency: String = BDT_SYMBOL,
    val openingDuePaisa: Long = 0L,
    val totalDueAddedPaisa: Long = 0L,
    val totalPaidPaisa: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val totalBilledPaisa: Long
        get() = Money.addExact(openingDuePaisa, totalDueAddedPaisa)

    val currentBalancePaisa: Long
        get() = Money.subtractExact(totalBilledPaisa, totalPaidPaisa)

    val balanceStatus: BalanceStatus
        get() = when {
            currentBalancePaisa > 0L -> BalanceStatus.DUE
            currentBalancePaisa < 0L -> BalanceStatus.ADVANCE
            else -> BalanceStatus.SETTLED
        }

    /**
     * Remaining due amount offered by the "Paid All" quick action when adding or editing an entry.
     */
    fun effectiveRemainingDueForEntry(editingEntry: LedgerEntry?): Long = when {
        editingEntry != null && editingEntry.type == EntryType.PAYMENT ->
            Money.addExact(currentBalancePaisa, editingEntry.amountPaisa).coerceAtLeast(0L)
        editingEntry != null && editingEntry.type == EntryType.DUE ->
            Money.subtractExact(currentBalancePaisa, editingEntry.amountPaisa).coerceAtLeast(0L)
        else ->
            currentBalancePaisa.coerceAtLeast(0L)
    }

    /**
     * Computes exact chronological running balance (in paisa) after each entry, starting from
     * [openingDuePaisa]. Keyed by `entry.id` so filtered views still show true historical balances.
     */
    fun computeRunningBalances(entries: List<LedgerEntry>): Map<String, Long> {
        if (entries.isEmpty()) return emptyMap()
        val ordered = entries.sortedWith(
            compareBy<LedgerEntry> { it.entryDateMillis }
                .thenBy { it.createdAtMillis }
                .thenBy { it.id }
        )
        val result = HashMap<String, Long>(ordered.size)
        var running = openingDuePaisa
        for (entry in ordered) {
            running = if (entry.type == EntryType.DUE) {
                Money.addExact(running, entry.amountPaisa)
            } else {
                Money.subtractExact(running, entry.amountPaisa)
            }
            result[entry.id] = running
        }
        return result
    }
}

data class LedgerSummary(
    val totalDuePaisa: Long,
    val totalBilledPaisa: Long,
    val totalPaidPaisa: Long,
    val activeAccountsCount: Int
) {
    companion object {
        fun from(ledgers: List<Ledger>): LedgerSummary {
            var totalDue = 0L
            var totalBilled = 0L
            var totalPaid = 0L
            var activeCount = 0
            for (ledger in ledgers) {
                val balance = ledger.currentBalancePaisa
                if (balance > 0L) {
                    totalDue = Money.addExact(totalDue, balance)
                    activeCount++
                }
                totalBilled = Money.addExact(totalBilled, ledger.totalBilledPaisa)
                totalPaid = Money.addExact(totalPaid, ledger.totalPaidPaisa)
            }
            return LedgerSummary(
                totalDuePaisa = totalDue,
                totalBilledPaisa = totalBilled,
                totalPaidPaisa = totalPaid,
                activeAccountsCount = activeCount
            )
        }
    }
}

data class LedgerEntry(
    val id: String = "",
    val ledgerId: String = "",
    val type: EntryType = EntryType.DUE,
    val amountPaisa: Long = 0L,
    val expression: String? = null,
    val note: String? = null,
    val entryDateMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class DriveBackupSummary(
    val fileId: String,
    val updatedAtMillis: Long,
    val ledgerCount: Int,
    val entryCount: Int,
    val rawJson: String
)

enum class BackupDotStatus {
    CONNECTED,
    PENDING,
    DISCONNECTED;

    companion object {
        fun resolve(profile: UserProfile, backupState: BackupState): BackupDotStatus = when {
            !profile.isGoogleConnected -> DISCONNECTED
            profile.hasPendingBackup ||
                backupState is BackupState.BackingUp ||
                backupState is BackupState.Error ||
                backupState is BackupState.NeedsReconnect -> PENDING
            else -> CONNECTED
        }
    }
}

sealed interface BackupState {
    data object Idle : BackupState
    data object BackingUp : BackupState
    data object Restoring : BackupState
    data class Success(val syncedAtMillis: Long) : BackupState
    data class NeedsReconnect(val message: String) : BackupState
    data class Error(val message: String) : BackupState
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
