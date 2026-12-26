package com.duebook.app.util

import java.math.BigDecimal
import java.math.MathContext

/**
 * Exact [BigDecimal]-backed recursive-descent arithmetic evaluator for ledger calculations.
 * Supports +, -, *, /, ×, ÷, −, decimals, unary signs, and parentheses without scripting engines.
 *
 * Intermediate arithmetic uses [MathContext.DECIMAL64] so expressions like `(10 / 3) * 3` resolve
 * accurately to `10` before rounding the final result to integer paisa via [Money.toPaisaOrNull].
 */
object ExpressionEvaluator {

    private val MATH_CONTEXT = MathContext.DECIMAL64
    private const val MAX_INTERMEDIATE_DIGITS = 30
    private const val OPERATOR_CHARS = "+-−×÷*/"
    private const val NORMALIZED_OPERATORS = "+-*/"

    private fun normalizeOperator(ch: Char): Char = when (ch) {
        '×' -> '*'
        '÷' -> '/'
        '−' -> '-'
        else -> ch
    }

    /**
     * Appends a calculator keypad token using standard calculator input rules:
     * - Prevents leading binary operators.
     * - Prevents duplicate consecutive operators and replaces the previous operator
     *   when a different operator is tapped.
     * - Prevents multiple decimal points inside the same number segment.
     */
    fun appendKey(current: String, key: String, maxLength: Int): String {
        if (key == "⌫") return current.dropLast(1)
        if (key.isEmpty()) return current

        val token = key.first()
        if (key.length == 1 && token in OPERATOR_CHARS) {
            val last = current.lastOrNull() ?: return current
            if (last == '.' || last == '(') return current
            if (last in OPERATOR_CHARS) {
                return if (normalizeOperator(last) == normalizeOperator(token)) {
                    current
                } else {
                    current.dropLast(1) + key
                }
            }
            if (current.length >= maxLength) return current
            return current + key
        }

        if (key == ".") {
            val segmentStart = current.indexOfLast { it in OPERATOR_CHARS || it == '(' || it == ')' }
            val currentSegment = if (segmentStart >= 0) current.substring(segmentStart + 1) else current
            if (currentSegment.contains('.')) return current
            if (current.length >= maxLength) return current
            return current + key
        }

        if (current.length + key.length > maxLength) return current
        return current + key
    }

    private fun hasConsecutiveOperators(cleaned: String): Boolean {
        for (i in 1 until cleaned.length) {
            if (cleaned[i - 1] in NORMALIZED_OPERATORS && cleaned[i] in NORMALIZED_OPERATORS) {
                return true
            }
        }
        return false
    }

    data class EvalResult(
        val amountPaisa: Long?,
        val hasOperators: Boolean,
        val error: String? = null,
        val isIncomplete: Boolean = false
    ) {
        val isPositiveValid: Boolean
            get() = error == null &&
                !isIncomplete &&
                amountPaisa != null &&
                amountPaisa > 0L &&
                amountPaisa <= Money.MAX_SINGLE_AMOUNT_PAISA

        val isNonNegativeValid: Boolean
            get() = error == null &&
                !isIncomplete &&
                amountPaisa != null &&
                amountPaisa in 0L..Money.MAX_SINGLE_AMOUNT_PAISA
    }

    fun evaluate(rawInput: String): EvalResult {
        val cleaned = rawInput
            .replace(" ", "")
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")

        if (cleaned.isEmpty()) {
            return EvalResult(amountPaisa = null, hasOperators = false)
        }

        if (!cleaned.all { it.isDigit() || it in "+-*/.()" }) {
            return EvalResult(amountPaisa = null, hasOperators = false, error = "Invalid character")
        }

        if (hasConsecutiveOperators(cleaned)) {
            return EvalResult(amountPaisa = null, hasOperators = true, error = "Invalid operator sequence")
        }

        val hasTrailingOperator = cleaned.last() in NORMALIZED_OPERATORS
        val normalized = if (hasTrailingOperator) cleaned.dropLast(1) else cleaned
        if (normalized.isEmpty()) {
            return EvalResult(amountPaisa = null, hasOperators = false, isIncomplete = hasTrailingOperator)
        }

        val hasOps = hasTrailingOperator ||
            normalized.drop(1).any { it in "+-*/" } ||
            normalized.contains('(')

        val parser = Parser(normalized)
        return try {
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                EvalResult(
                    amountPaisa = null,
                    hasOperators = hasOps,
                    error = if (parser.peekChar() == '.') "Check expression" else "Incomplete expression",
                    isIncomplete = parser.peekChar() != '.'
                )
            } else {
                val paisa = Money.toPaisaOrNull(result)
                when {
                    paisa == null -> EvalResult(
                        amountPaisa = null,
                        hasOperators = hasOps,
                        error = "Amount is too large"
                    )
                    paisa > Money.MAX_SINGLE_AMOUNT_PAISA || paisa < -Money.MAX_SINGLE_AMOUNT_PAISA -> EvalResult(
                        amountPaisa = paisa,
                        hasOperators = hasOps,
                        error = "Amount is too large"
                    )
                    else -> EvalResult(
                        amountPaisa = paisa,
                        hasOperators = hasOps,
                        isIncomplete = hasTrailingOperator
                    )
                }
            }
        } catch (_: DivisionByZeroException) {
            EvalResult(amountPaisa = null, hasOperators = hasOps, error = "Cannot divide by zero")
        } catch (_: ArithmeticException) {
            EvalResult(amountPaisa = null, hasOperators = hasOps, error = "Amount is too large")
        } catch (_: IllegalArgumentException) {
            EvalResult(
                amountPaisa = null,
                hasOperators = hasOps,
                error = "Check expression",
                isIncomplete = hasTrailingOperator
            )
        }
    }

    private class DivisionByZeroException : RuntimeException()

    private class Parser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        fun peekChar(): Char? = if (pos < src.length) src[pos] else null

        private fun eat(expected: Char): Boolean {
            if (peekChar() == expected) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): BigDecimal {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+') -> x = x.add(parseTerm(), MATH_CONTEXT)
                    eat('-') -> x = x.subtract(parseTerm(), MATH_CONTEXT)
                    else -> return x
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*') -> x = x.multiply(parseFactor(), MATH_CONTEXT)
                    eat('/') -> {
                        val divisor = parseFactor()
                        if (divisor.compareTo(BigDecimal.ZERO) == 0) {
                            throw DivisionByZeroException()
                        }
                        x = x.divide(divisor, MATH_CONTEXT)
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): BigDecimal {
            if (eat('+')) return parseFactor()
            if (eat('-')) return parseFactor().negate(MATH_CONTEXT)

            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing parenthesis")
                return x
            }

            val start = pos
            var seenDot = false
            while (true) {
                val ch = peekChar() ?: break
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
            if (token.length > MAX_INTERMEDIATE_DIGITS) throw ArithmeticException("Number too long")
            return try {
                BigDecimal(token)
            } catch (_: NumberFormatException) {
                throw IllegalArgumentException("Invalid number")
            }
        }
    }
}
