package com.duebook.app

import com.duebook.app.data.backup.BackupSerializer
import com.duebook.app.data.local.LedgerEntity
import com.duebook.app.data.local.LedgerEntryEntity
import com.duebook.app.data.local.ProfileEntity
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.util.ExpressionEvaluator
import com.duebook.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DueBookCoreTests {

    @Test
    fun `backup serializer round-trips profile, ledgers, and entries cleanly`() {
        val profile = ProfileEntity(
            displayName = "Hamza Store",
            bio = "Daily dues",
            themeMode = ThemeMode.DARK.name,
            sortOrder = SortOrder.NAME_ASC.name,
            compactCards = true
        )
        val ledgers = listOf(
            LedgerEntity(
                id = "l1",
                name = "Rahim Grocery",
                category = LedgerCategory.SHOP.name,
                phone = "01711000000",
                openingDue = 250.5,
                totalDueAdded = 999.0, // intentionally wrong; deserializer must recompute from entries
                totalPaid = 999.0,
                createdAtMillis = 1000L,
                updatedAtMillis = 2000L
            )
        )
        val entries = listOf(
            LedgerEntryEntity(
                id = "e1",
                ledgerId = "l1",
                type = EntryType.DUE.name,
                amount = 195.0,
                expression = "120+45+30",
                note = "Rice and oil",
                entryDateMillis = 1500L,
                createdAtMillis = 1500L,
                updatedAtMillis = 1500L
            ),
            LedgerEntryEntity(
                id = "e2",
                ledgerId = "l1",
                type = EntryType.PAYMENT.name,
                amount = 100.0,
                note = "Cash",
                entryDateMillis = 1600L,
                createdAtMillis = 1600L,
                updatedAtMillis = 1600L
            ),
            LedgerEntryEntity(
                id = "orphan",
                ledgerId = "missing_ledger",
                type = EntryType.DUE.name,
                amount = 50.0,
                entryDateMillis = 1700L,
                createdAtMillis = 1700L,
                updatedAtMillis = 1700L
            )
        )

        val json = BackupSerializer.serialize(profile, ledgers, entries, updatedAtMillis = 5000L)
        val restored = BackupSerializer.deserialize(json)

        assertEquals(5000L, restored.updatedAtMillis)
        assertEquals("Hamza Store", restored.profile.displayName)
        assertEquals(ThemeMode.DARK.name, restored.profile.themeMode)
        assertTrue(restored.profile.compactCards)
        assertEquals(1, restored.ledgers.size)
        assertEquals(2, restored.entries.size) // orphan dropped
        assertEquals(195.0, restored.ledgers[0].totalDueAdded, 0.001)
        assertEquals(100.0, restored.ledgers[0].totalPaid, 0.001)
        assertEquals("120+45+30", restored.entries[0].expression)
    }

    @Test
    fun `expression evaluator handles basic math, rounding, incomplete ops, and division by zero`() {
        val sum = ExpressionEvaluator.evaluate("120 + 45 + 30")
        assertEquals(195.0, sum.value!!, 0.001)
        assertTrue(sum.hasOperators)
        assertNull(sum.error)

        assertEquals(100.01, ExpressionEvaluator.roundToCents(100.005), 0.0001)

        val incomplete = ExpressionEvaluator.evaluate("120+")
        assertEquals(120.0, incomplete.value!!, 0.001)
        assertTrue(incomplete.isIncomplete)

        val divZero = ExpressionEvaluator.evaluate("100 / 0")
        assertNull(divZero.value)
        assertNotNull(divZero.error)
    }

    @Test
    fun `formatters format BDT amounts and timezone-safe dates properly`() {
        assertEquals("৳ 250", Formatters.formatAmount(250.0))
        assertEquals("৳ 1,250.50", Formatters.formatAmount(1250.5))
        assertEquals("250", Formatters.formatNumberPlain(250.0))
        assertEquals("250.5", Formatters.formatNumberPlain(250.50))

        val now = System.currentTimeMillis()
        val utc = Formatters.localMillisToUtcPickerMillis(now)
        val roundTripped = Formatters.utcPickerMillisToLocalMillis(utc, now)
        assertEquals(Formatters.formatFullDate(now), Formatters.formatFullDate(roundTripped))
    }
}
