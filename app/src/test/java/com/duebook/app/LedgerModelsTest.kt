package com.duebook.app

import com.duebook.app.model.BackupDotStatus
import com.duebook.app.model.BackupState
import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.LedgerSummary
import com.duebook.app.model.UserProfile
import com.duebook.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerModelsTest {

    @Test
    fun `ledger balance and status are exact integer paisa calculations`() {
        val dueLedger = Ledger(
            id = "1",
            name = "Corner Shop",
            openingDuePaisa = 10_000L,
            totalDueAddedPaisa = 5_050L,
            totalPaidPaisa = 15_049L
        )
        assertEquals(15_050L, dueLedger.totalBilledPaisa)
        assertEquals(1L, dueLedger.currentBalancePaisa)
        assertEquals(BalanceStatus.DUE, dueLedger.balanceStatus)

        val settledLedger = dueLedger.copy(totalPaidPaisa = 15_050L)
        assertEquals(0L, settledLedger.currentBalancePaisa)
        assertEquals(BalanceStatus.SETTLED, settledLedger.balanceStatus)

        val advanceLedger = dueLedger.copy(totalPaidPaisa = 15_051L)
        assertEquals(-1L, advanceLedger.currentBalancePaisa)
        assertEquals(BalanceStatus.ADVANCE, advanceLedger.balanceStatus)
    }

    @Test
    fun `effectiveRemainingDueForEntry computes Paid All accurately for add and edit`() {
        val ledger = Ledger(
            id = "1",
            name = "Rahim",
            openingDuePaisa = 20_000L,
            totalDueAddedPaisa = 10_000L,
            totalPaidPaisa = 12_000L
        ) // current balance = 180.00 (18_000L)

        assertEquals(18_000L, ledger.effectiveRemainingDueForEntry(null))

        val existingPayment = LedgerEntry(
            id = "e1",
            ledgerId = "1",
            type = EntryType.PAYMENT,
            amountPaisa = 5_000L
        )
        assertEquals(23_000L, ledger.effectiveRemainingDueForEntry(existingPayment))

        val existingDue = LedgerEntry(
            id = "e2",
            ledgerId = "1",
            type = EntryType.DUE,
            amountPaisa = 10_000L
        )
        assertEquals(8_000L, ledger.effectiveRemainingDueForEntry(existingDue))

        val oversizedDue = existingDue.copy(amountPaisa = 50_000L)
        assertEquals(0L, ledger.effectiveRemainingDueForEntry(oversizedDue))
    }

    @Test
    fun `LedgerSummary aggregates multiple ledgers without counting advance balances as due`() {
        val ledgers = listOf(
            Ledger(id = "1", name = "A", openingDuePaisa = 10_000L, totalDueAddedPaisa = 5_000L, totalPaidPaisa = 3_000L), // due 120
            Ledger(id = "2", name = "B", openingDuePaisa = 0L, totalDueAddedPaisa = 10_000L, totalPaidPaisa = 10_000L),   // settled 0
            Ledger(id = "3", name = "C", openingDuePaisa = 0L, totalDueAddedPaisa = 5_000L, totalPaidPaisa = 8_000L)     // advance -30
        )

        val summary = LedgerSummary.from(ledgers)
        assertEquals(12_000L, summary.totalDuePaisa)
        assertEquals(30_000L, summary.totalBilledPaisa)
        assertEquals(21_000L, summary.totalPaidPaisa)
        assertEquals(1, summary.activeAccountsCount)
    }

    @Test
    fun `formatters build exact share summary and preserve timezone-safe dates`() {
        val ledger = Ledger(
            id = "1",
            name = "Pharmacy",
            category = LedgerCategory.PHARMACY,
            phone = "01711000000",
            openingDuePaisa = 10_000L,
            totalDueAddedPaisa = 25_050L,
            totalPaidPaisa = 15_000L
        )
        val entries = listOf(
            LedgerEntry(
                id = "e1",
                ledgerId = "1",
                type = EntryType.DUE,
                amountPaisa = 25_050L,
                note = "Medicine",
                entryDateMillis = 1_700_000_000_000L,
                createdAtMillis = 1_700_000_000_000L
            ),
            LedgerEntry(
                id = "e2",
                ledgerId = "1",
                type = EntryType.PAYMENT,
                amountPaisa = 15_000L,
                entryDateMillis = 1_700_086_400_000L,
                createdAtMillis = 1_700_086_400_000L
            )
        )

        val summary = Formatters.buildShareSummary(ledger, entries)
        assertTrue(summary.contains("Previous Due: ৳ 100"))
        assertTrue(summary.contains("Due Added: ৳ 250.50"))
        assertTrue(summary.contains("Total Paid: ৳ 150"))
        assertTrue(summary.contains("Current Due: ৳ 200.50"))
        assertTrue(summary.contains("+ Due ৳ 250.50 (Medicine)"))
        assertTrue(summary.contains("- Paid ৳ 150"))

        val now = System.currentTimeMillis()
        val utc = Formatters.localMillisToUtcPickerMillis(now)
        val roundTripped = Formatters.utcPickerMillisToLocalMillis(utc, now)
        assertEquals(Formatters.formatFullDate(now), Formatters.formatFullDate(roundTripped))
        assertEquals("", Formatters.formatTime(0L))
        assertTrue(Formatters.formatTime(now).contains("M"))
        assertEquals("Unknown date", Formatters.formatDateTime(0L))
        assertEquals("Unknown date", Formatters.formatDateTime(-1L))
        assertTrue(Formatters.formatDateTime(now).contains("•"))
    }

    @Test
    fun `computeRunningBalances calculates true chronological balances regardless of input order`() {
        val ledger = Ledger(
            id = "1",
            name = "Shop",
            openingDuePaisa = 10_000L // 100
        )
        // Intentionally provided newest-first (as returned by SQLite DESC query)
        val entries = listOf(
            LedgerEntry(id = "e3", ledgerId = "1", type = EntryType.PAYMENT, amountPaisa = 25_000L, entryDateMillis = 3_000L, createdAtMillis = 3_000L),
            LedgerEntry(id = "e2", ledgerId = "1", type = EntryType.DUE, amountPaisa = 5_000L, entryDateMillis = 2_000L, createdAtMillis = 2_000L),
            LedgerEntry(id = "e1b", ledgerId = "1", type = EntryType.PAYMENT, amountPaisa = 2_000L, entryDateMillis = 1_000L, createdAtMillis = 1_500L),
            LedgerEntry(id = "e1a", ledgerId = "1", type = EntryType.DUE, amountPaisa = 8_000L, entryDateMillis = 1_000L, createdAtMillis = 1_000L)
        )

        assertTrue(ledger.computeRunningBalances(emptyList()).isEmpty())
        val balances = ledger.computeRunningBalances(entries)
        assertEquals(18_000L, balances["e1a"]) // 100 + 80
        assertEquals(16_000L, balances["e1b"]) // 180 - 20
        assertEquals(21_000L, balances["e2"])  // 160 + 50
        assertEquals(-4_000L, balances["e3"])  // 210 - 250 (advance)
    }

    @Test
    fun `BackupDotStatus resolves disconnected, connected, and pending states accurately`() {
        val disconnected = UserProfile(googleEmail = "")
        assertEquals(BackupDotStatus.DISCONNECTED, BackupDotStatus.resolve(disconnected, BackupState.Idle))

        val connectedClean = UserProfile(googleEmail = "user@example.com", hasPendingBackup = false)
        assertEquals(BackupDotStatus.CONNECTED, BackupDotStatus.resolve(connectedClean, BackupState.Idle))
        assertEquals(BackupDotStatus.CONNECTED, BackupDotStatus.resolve(connectedClean, BackupState.Success(1_000L)))

        val connectedPending = connectedClean.copy(hasPendingBackup = true)
        assertEquals(BackupDotStatus.PENDING, BackupDotStatus.resolve(connectedPending, BackupState.Idle))
        assertEquals(BackupDotStatus.PENDING, BackupDotStatus.resolve(connectedClean, BackupState.BackingUp))
        assertEquals(BackupDotStatus.PENDING, BackupDotStatus.resolve(connectedClean, BackupState.Error("Offline")))
        assertEquals(BackupDotStatus.PENDING, BackupDotStatus.resolve(connectedClean, BackupState.NeedsReconnect("Expired")))
    }
}
