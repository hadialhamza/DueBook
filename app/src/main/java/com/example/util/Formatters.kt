package com.example.util

import com.example.model.EntryType
import com.example.model.Ledger
import com.example.model.LedgerEntry
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    fun formatAmount(amount: Double, currency: String, showSign: Boolean = false): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            val isWhole = abs(amount - amount.toLong()) < 0.005
            minimumFractionDigits = if (isWhole) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = formatter.format(abs(amount))
        val sign = when {
            amount < -0.004 -> "-"
            showSign && amount > 0.004 -> "+"
            else -> ""
        }
        return "$sign$currency $formatted"
    }

    fun formatNumberPlain(amount: Double): String {
        val rounded = ExpressionEvaluator.roundToCents(amount)
        return if (abs(rounded - rounded.toLong()) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded)
        }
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

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun isYesterday(now: Calendar, target: Calendar): Boolean {
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(yesterday, target)
    }

    fun buildShareSummary(ledger: Ledger, entries: List<LedgerEntry>): String {
        val sb = StringBuilder()
        val currency = ledger.currency
        sb.appendLine("DueBook Summary: ${ledger.name}")
        sb.appendLine("Category: ${ledger.categoryEnum.label}")
        if (!ledger.phone.isNullOrBlank()) {
            sb.appendLine("Phone: ${ledger.phone}")
        }
        sb.appendLine("------------------------")
        sb.appendLine("Previous Due: ${formatAmount(ledger.openingDue, currency)}")
        sb.appendLine("Due Added: ${formatAmount(ledger.totalDueAdded, currency)}")
        sb.appendLine("Total Paid: ${formatAmount(ledger.totalPaid, currency)}")
        val balanceLabel = when {
            ledger.currentBalance > 0.004 -> "Current Due: ${formatAmount(ledger.currentBalance, currency)}"
            ledger.currentBalance < -0.004 -> "Advance Balance: ${formatAmount(abs(ledger.currentBalance), currency)}"
            else -> "Status: Settled (${formatAmount(0.0, currency)})"
        }
        sb.appendLine(balanceLabel)

        val recent = entries.sortedByDescending { it.entryDateMillis }.take(10)
        if (recent.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Recent Entries:")
            recent.forEach { entry ->
                val dateStr = formatFullDate(entry.entryDateMillis)
                val prefix = if (entry.entryTypeEnum == EntryType.DUE) "+ Due" else "- Paid"
                val detail = entry.note?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                sb.appendLine("$dateStr | $prefix ${formatAmount(entry.amount, currency)}$detail")
            }
        }
        sb.appendLine("------------------------")
        sb.append("Tracked with DueBook")
        return sb.toString()
    }
}
