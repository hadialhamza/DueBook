package com.duebook.app.util

import com.duebook.app.model.BDT_SYMBOL
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Single source of truth for exact monetary representation, rounding, validation, and formatting.
 *
 * All money values are stored and calculated in integer minor units (paisa, where ৳ 1.00 = 100 paisa)
 * to eliminate IEEE-754 floating-point precision drift across totals, logs, and history.
 */
object Money {
    const val MINOR_UNIT_SCALE = 2
    const val MAX_SINGLE_AMOUNT_PAISA = 10_000_000_000L   // ৳ 100,000,000.00
    const val MAX_TOTAL_AMOUNT_PAISA = 100_000_000_000L   // ৳ 1,000,000,000.00

    val MAX_SINGLE_AMOUNT: BigDecimal = paisaToBigDecimal(MAX_SINGLE_AMOUNT_PAISA)

    fun paisaToBigDecimal(paisa: Long): BigDecimal =
        BigDecimal.valueOf(paisa, MINOR_UNIT_SCALE)

    /**
     * Rounds a [BigDecimal] to paisa using standard half-up rounding.
     * Returns null if the value exceeds [Long] bounds.
     */
    fun toPaisaOrNull(value: BigDecimal): Long? {
        return try {
            value
                .setScale(MINOR_UNIT_SCALE, RoundingMode.HALF_UP)
                .movePointRight(MINOR_UNIT_SCALE)
                .longValueExact()
        } catch (_: ArithmeticException) {
            null
        }
    }

    /**
     * Overflow-safe addition for paisa values.
     * Throws [IllegalArgumentException] when the sum would overflow [Long].
     */
    fun addExact(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (_: ArithmeticException) {
        throw IllegalArgumentException("Amount exceeds the maximum supported limit.")
    }

    /**
     * Overflow-safe subtraction for paisa values.
     * Throws [IllegalArgumentException] when the difference would overflow [Long].
     */
    fun subtractExact(a: Long, b: Long): Long = try {
        Math.subtractExact(a, b)
    } catch (_: ArithmeticException) {
        throw IllegalArgumentException("Amount exceeds the maximum supported limit.")
    }

    fun formatAmount(amountPaisa: Long, showSign: Boolean = false): String {
        val absPaisa = if (amountPaisa == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountPaisa)
        val decimal = paisaToBigDecimal(absPaisa)
        val isWhole = absPaisa % 100L == 0L

        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (isWhole) 0 else MINOR_UNIT_SCALE
            maximumFractionDigits = MINOR_UNIT_SCALE
        }
        val formatted = formatter.format(decimal)
        val sign = when {
            amountPaisa < 0L -> "-"
            showSign && amountPaisa > 0L -> "+"
            else -> ""
        }
        return "$sign$BDT_SYMBOL $formatted"
    }

    fun formatPlain(amountPaisa: Long): String {
        val decimal = paisaToBigDecimal(amountPaisa).stripTrailingZeros()
        return decimal.toPlainString()
    }
}
