package com.duebook.app

import com.duebook.app.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun `formatAmount formats whole, fractional, negative, signed, and large BDT amounts accurately`() {
        assertEquals("৳ 0", Money.formatAmount(0L))
        assertEquals("৳ 250", Money.formatAmount(25_000L))
        assertEquals("৳ 1,250.50", Money.formatAmount(125_050L))
        assertEquals("৳ 1,250.05", Money.formatAmount(125_005L))
        assertEquals("-৳ 100.25", Money.formatAmount(-10_025L))
        assertEquals("+৳ 100.25", Money.formatAmount(10_025L, showSign = true))
        assertEquals("৳ 0", Money.formatAmount(0L, showSign = true))
        assertEquals("৳ 100,000,000", Money.formatAmount(Money.MAX_SINGLE_AMOUNT_PAISA))
    }

    @Test
    fun `formatPlain strips trailing zeros without floating point artifacts`() {
        assertEquals("0", Money.formatPlain(0L))
        assertEquals("250", Money.formatPlain(25_000L))
        assertEquals("250.5", Money.formatPlain(25_050L))
        assertEquals("250.25", Money.formatPlain(25_025L))
        assertEquals("-10.05", Money.formatPlain(-1_005L))
    }

    @Test
    fun `toPaisaOrNull applies half-up rounding and rejects Long overflow`() {
        assertEquals(10_001L, Money.toPaisaOrNull(BigDecimal("100.005")))
        assertEquals(10_000L, Money.toPaisaOrNull(BigDecimal("100.004")))
        assertEquals(-10_001L, Money.toPaisaOrNull(BigDecimal("-100.005")))
        assertEquals(30L, Money.toPaisaOrNull(BigDecimal("0.1").add(BigDecimal("0.2"))))
        assertNull(Money.toPaisaOrNull(BigDecimal("99999999999999999999")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `addExact throws on Long overflow`() {
        Money.addExact(Long.MAX_VALUE, 1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `subtractExact throws on Long underflow`() {
        Money.subtractExact(Long.MIN_VALUE, 1L)
    }
}
