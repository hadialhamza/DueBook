package com.example.util

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Safe recursive-descent arithmetic expression evaluator for built-in ledger calculations.
 * Supports +, -, *, /, ×, ÷, decimals, and parentheses without using eval/scripting engines.
 */
object ExpressionEvaluator {

    data class EvalResult(
        val value: Double?,
        val hasOperators: Boolean,
        val error: String? = null
    )

    fun evaluate(rawInput: String): EvalResult {
        val cleaned = rawInput
            .replace(" ", "")
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")

        if (cleaned.isEmpty()) {
            return EvalResult(value = null, hasOperators = false)
        }

        // Reject invalid characters
        if (!cleaned.all { it.isDigit() || it in "+-*/.()" }) {
            return EvalResult(value = null, hasOperators = false, error = "Invalid character")
        }

        // Allow live typing with a trailing operator by stripping trailing operators for preview
        var normalized = cleaned
        while (normalized.isNotEmpty() && normalized.last() in "+-*/") {
            normalized = normalized.dropLast(1)
        }
        if (normalized.isEmpty()) {
            return EvalResult(value = null, hasOperators = false)
        }

        val hasOps = normalized.drop(1).any { it in "+-*/" } || normalized.contains('(')
        val parser = Parser(normalized)
        return try {
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                EvalResult(value = null, hasOperators = hasOps, error = "Incomplete expression")
            } else if (!result.isFinite()) {
                EvalResult(value = null, hasOperators = hasOps, error = "Cannot divide by zero")
            } else {
                EvalResult(value = roundToCents(result), hasOperators = hasOps)
            }
        } catch (_: IllegalArgumentException) {
            EvalResult(value = null, hasOperators = hasOps, error = "Check expression")
        }
    }

    fun roundToCents(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (abs(rounded) < 0.0001) 0.0 else rounded
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun eat(expected: Char): Boolean {
            if (peek() == expected) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*') -> x *= parseFactor()
                    eat('/') -> {
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-12) return Double.NaN
                        x /= divisor
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()

            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing parenthesis")
                return x
            }

            val start = pos
            var seenDot = false
            while (true) {
                val ch = peek() ?: break
                if (ch.isDigit()) {
                    pos++
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    pos++
                } else {
                    break
                }
            }

            if (pos == start) throw IllegalArgumentException("Expected number")
            val token = src.substring(start, pos)
            if (token == ".") throw IllegalArgumentException("Invalid number")
            return token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number")
        }
    }
}
