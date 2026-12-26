package com.duebook.app.util

import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Date/time formatting, Material DatePicker timezone helpers, and shareable summary builder.
 * Monetary formatting lives exclusively in [Money].
 */
object Formatters {

    private const val SHARE_ENTRY_LIMIT = 10

    /**
     * Converts a local timestamp to UTC midnight epoch millis for Material3 DatePicker.
     */
    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }
        return utcCal.timeInMillis
    }

    /**
     * Converts a UTC midnight date returned by Material3 DatePicker back to a local timestamp
     * preserving the current/reference time of day (avoids timezone off-by-one dates).
     */
    fun utcPickerMillisToLocalMillis(utcMillis: Long, referenceLocalMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val refCal = Calendar.getInstance().apply { timeInMillis = referenceLocalMillis }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, refCal.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, refCal.get(Calendar.MINUTE))
            set(Calendar.SECOND, refCal.get(Calendar.SECOND))
            set(Calendar.MILLISECOND, refCal.get(Calendar.MILLISECOND))
        }.timeInMillis
    }

    fun formatDateLabel(millis: Long): String {
        if (millis <= 0L) return "Unknown date"
        val nowCal = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply { timeInMillis = millis }

        return when {
            isSameDay(nowCal, targetCal) -> "Today"
            isYesterday(nowCal, targetCal) -> "Yesterday"
            nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) ->
                SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
            else ->
                SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
        }
    }

    fun formatFullDate(millis: Long): String {
        if (millis <= 0L) return "Unknown date"
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return ""
        return SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "Unknown date"
        return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(Date(millis))
    }

    fun formatRelativeSync(millis: Long): String {
        if (millis <= 0L) return "Not backed up yet"
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
        val dateLbl = formatDateLabel(millis)
        return "$dateLbl at $timeFmt"
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun isYesterday(now: Calendar, target: Calendar): Boolean {
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(yesterday, target)
    }

    fun buildShareSummary(ledger: Ledger, entries: List<LedgerEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("DueBook Summary: ${ledger.name}")
        sb.appendLine("Category: ${ledger.category.label}")
        if (!ledger.phone.isNullOrBlank()) {
            sb.appendLine("Phone: ${ledger.phone}")
        }
        if (!ledger.address.isNullOrBlank()) {
            sb.appendLine("Address: ${ledger.address}")
        }
        sb.appendLine("------------------------")
        sb.appendLine("Previous Due: ${Money.formatAmount(ledger.openingDuePaisa)}")
        sb.appendLine("Due Added: ${Money.formatAmount(ledger.totalDueAddedPaisa)}")
        sb.appendLine("Total Paid: ${Money.formatAmount(ledger.totalPaidPaisa)}")
        val balanceLabel = when (ledger.balanceStatus) {
            BalanceStatus.DUE -> "Current Due: ${Money.formatAmount(ledger.currentBalancePaisa)}"
            BalanceStatus.ADVANCE -> "Advance Balance: ${Money.formatAmount(abs(ledger.currentBalancePaisa))}"
            BalanceStatus.SETTLED -> "Status: Settled (${Money.formatAmount(0L)})"
        }
        sb.appendLine(balanceLabel)

        val sorted = entries.sortedWith(
            compareByDescending<LedgerEntry> { it.entryDateMillis }
                .thenByDescending { it.createdAtMillis }
        )
        val recent = sorted.take(SHARE_ENTRY_LIMIT)
        if (recent.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Recent Entries:")
            recent.forEach { entry ->
                val dateStr = formatFullDate(entry.entryDateMillis)
                val prefix = if (entry.type == EntryType.DUE) "+ Due" else "- Paid"
                val detail = entry.note?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                sb.appendLine("$dateStr | $prefix ${Money.formatAmount(entry.amountPaisa)}$detail")
            }
            val omitted = sorted.size - recent.size
            if (omitted > 0) {
                sb.appendLine("...and $omitted earlier entry(ies)")
            }
        }
        sb.appendLine("------------------------")
        sb.append("Tracked with DueBook")
        return sb.toString()
    }
}
