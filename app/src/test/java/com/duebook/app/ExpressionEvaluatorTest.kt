package com.duebook.app

import com.duebook.app.util.ExpressionEvaluator
import com.duebook.app.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEvaluatorTest {

    @Test
    fun `empty input returns null value and invalid flags`() {
        val res = ExpressionEvaluator.evaluate("")
        assertNull(res.amountPaisa)
        assertFalse(res.hasOperators)
        assertFalse(res.isPositiveValid)
        assertFalse(res.isNonNegativeValid)
        assertNull(res.error)
    }

    @Test
    fun `evaluates basic arithmetic, unicode operators, precedence, and parentheses`() {
        val sum = ExpressionEvaluator.evaluate("120 + 45 + 30")
        assertEquals(19_500L, sum.amountPaisa)
        assertTrue(sum.hasOperators)
        assertTrue(sum.isPositiveValid)

        val precedence = ExpressionEvaluator.evaluate("100 + 20 × 3 − 60 ÷ 2")
        assertEquals(13_000L, precedence.amountPaisa)
        assertTrue(precedence.isPositiveValid)

        val parens = ExpressionEvaluator.evaluate("(120 + 30) * 2.5")
        assertEquals(37_500L, parens.amountPaisa)
        assertTrue(parens.hasOperators)

        val commaNumber = ExpressionEvaluator.evaluate("1,250.50")
        assertEquals(125_050L, commaNumber.amountPaisa)
        assertFalse(commaNumber.hasOperators)
    }

    @Test
    fun `BigDecimal arithmetic avoids floating-point precision drift`() {
        assertEquals(30L, ExpressionEvaluator.evaluate("0.1 + 0.2").amountPaisa)
        assertEquals(1_000L, ExpressionEvaluator.evaluate("(10 / 3) * 3").amountPaisa)
        assertEquals(10_001L, ExpressionEvaluator.evaluate("100.005").amountPaisa)
        assertEquals(1_000_000L, ExpressionEvaluator.evaluate("1 / 0.0001").amountPaisa)
        assertEquals(300_000L, ExpressionEvaluator.evaluate("1000 * 3").amountPaisa)
    }

    @Test
    fun `incomplete trailing operator shows preview but blocks save`() {
        val incomplete = ExpressionEvaluator.evaluate("120+")
        assertEquals(12_000L, incomplete.amountPaisa)
        assertTrue(incomplete.isIncomplete)
        assertTrue(incomplete.hasOperators)
        assertFalse(incomplete.isPositiveValid)
        assertFalse(incomplete.isNonNegativeValid)
        assertNull(incomplete.error)
    }

    @Test
    fun `zero and negative numbers obey positive vs non-negative validation`() {
        val zero = ExpressionEvaluator.evaluate("0")
        assertEquals(0L, zero.amountPaisa)
        assertFalse(zero.isPositiveValid)
        assertTrue(zero.isNonNegativeValid)

        val neg = ExpressionEvaluator.evaluate("-50")
        assertEquals(-5_000L, neg.amountPaisa)
        assertFalse(neg.isPositiveValid)
        assertFalse(neg.isNonNegativeValid)
    }

    @Test
    fun `rejects division by zero, malformed expressions, invalid chars, and oversized amounts`() {
        val divZero = ExpressionEvaluator.evaluate("100 / 0")
        assertNull(divZero.amountPaisa)
        assertEquals("Cannot divide by zero", divZero.error)

        val multiDot = ExpressionEvaluator.evaluate("1.2.3")
        assertNull(multiDot.amountPaisa)
        assertNotNull(multiDot.error)

        val unclosedParen = ExpressionEvaluator.evaluate("(100 + 20")
        assertNull(unclosedParen.amountPaisa)
        assertNotNull(unclosedParen.error)

        val invalidChar = ExpressionEvaluator.evaluate("100abc")
        assertNull(invalidChar.amountPaisa)
        assertEquals("Invalid character", invalidChar.error)

        val tooLarge = ExpressionEvaluator.evaluate("100000001")
        assertEquals("Amount is too large", tooLarge.error)
        assertFalse(tooLarge.isPositiveValid)

        val exactMax = ExpressionEvaluator.evaluate(Money.formatPlain(Money.MAX_SINGLE_AMOUNT_PAISA))
        assertEquals(Money.MAX_SINGLE_AMOUNT_PAISA, exactMax.amountPaisa)
        assertTrue(exactMax.isPositiveValid)

        val hugeDigits = ExpressionEvaluator.evaluate("9".repeat(35))
        assertNull(hugeDigits.amountPaisa)
        assertEquals("Amount is too large", hugeDigits.error)
    }
}
