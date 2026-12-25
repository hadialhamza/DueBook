package com.duebook.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.duebook.app.data.DueBookRepository
import com.duebook.app.data.backup.BackupSerializer
import com.duebook.app.data.local.DueBookDatabase
import com.duebook.app.data.local.LedgerEntity
import com.duebook.app.data.local.LedgerEntryEntity
import com.duebook.app.data.local.ProfileEntity
import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.util.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integration tests running against a real in-memory Room SQLite database (with foreign key
 * constraints enabled) to verify calculations, logs, history persistence, cascading rules,
 * validation, and backup restoration end-to-end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DueBookRepositoryTest {

    private lateinit var database: DueBookDatabase
    private lateinit var repository: DueBookRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DueBookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DueBookRepository(context, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `adding due and payment entries keeps full history and computes exact SQL totals`() = runTest {
        val ledgerId = repository.createLedger(
            name = "Rahim Grocery",
            category = LedgerCategory.SHOP,
            openingDuePaisa = 10_000L, // ৳ 100.00
            phone = "01711000000",
            address = "Market Road",
            note = null
        ).getOrThrow()

        assertTrue(
            repository.addEntry(
                ledgerId = ledgerId,
                type = EntryType.DUE,
                amountPaisa = 10L, // ৳ 0.10
                expression = null,
                note = "Small item 1",
                entryDateMillis = 1_000L
            ).isSuccess
        )
        assertTrue(
            repository.addEntry(
                ledgerId = ledgerId,
                type = EntryType.DUE,
                amountPaisa = 20L, // ৳ 0.20
                expression = null,
                note = "Small item 2",
                entryDateMillis = 2_000L
            ).isSuccess
        )
        assertTrue(
            repository.addEntry(
                ledgerId = ledgerId,
                type = EntryType.PAYMENT,
                amountPaisa = 5_000L, // ৳ 50.00
                expression = "20 + 30",
                note = "Cash payment",
                entryDateMillis = 3_000L
            ).isSuccess
        )

        val entries = repository.observeEntries(ledgerId).first()
        assertEquals(3, entries.size)
        // Sorted newest entryDateMillis first
        assertEquals("Cash payment", entries[0].note)
        assertEquals("20 + 30", entries[0].expression)
        assertEquals(EntryType.PAYMENT, entries[0].type)
        assertEquals("Small item 2", entries[1].note)
        assertEquals("Small item 1", entries[2].note)

        val ledger = repository.observeLedger(ledgerId).first()!!
        assertEquals(10_000L, ledger.openingDuePaisa)
        assertEquals(30L, ledger.totalDueAddedPaisa)
        assertEquals(5_000L, ledger.totalPaidPaisa)
        assertEquals(5_030L, ledger.currentBalancePaisa)
        assertEquals(BalanceStatus.DUE, ledger.balanceStatus)

        val allLedgers = repository.observeLedgers().first()
        assertEquals(1, allLedgers.size)
        assertEquals(5_030L, allLedgers[0].currentBalancePaisa)
    }

    @Test
    fun `updating ledger details preserves all existing entries and recalculates balance`() = runTest {
        val ledgerId = repository.createLedger(
            name = "Old Name",
            category = LedgerCategory.SHOP,
            openingDuePaisa = 5_000L,
            phone = null,
            address = null,
            note = null
        ).getOrThrow()

        repository.addEntry(ledgerId, EntryType.DUE, 12_500L, "100+25", "Rice", 1_000L).getOrThrow()
        repository.addEntry(ledgerId, EntryType.PAYMENT, 7_500L, null, "Cash", 2_000L).getOrThrow()

        repository.updateLedger(
            ledgerId = ledgerId,
            name = "Updated Name",
            category = LedgerCategory.FOOD,
            openingDuePaisa = 20_000L,
            phone = "01800000000",
            address = "New Road",
            note = "VIP"
        ).getOrThrow()

        val entries = repository.observeEntries(ledgerId).first()
        assertEquals(2, entries.size)

        val updated = repository.observeLedger(ledgerId).first()!!
        assertEquals("Updated Name", updated.name)
        assertEquals(LedgerCategory.FOOD, updated.category)
        assertEquals(20_000L, updated.openingDuePaisa)
        assertEquals(12_500L, updated.totalDueAddedPaisa)
        assertEquals(7_500L, updated.totalPaidPaisa)
        assertEquals(25_000L, updated.currentBalancePaisa)
    }

    @Test
    fun `updating and deleting entries updates totals and keeps sibling entries intact`() = runTest {
        val ledgerId = repository.createLedger(
            name = "Pharmacy",
            category = LedgerCategory.PHARMACY,
            openingDuePaisa = 0L,
            phone = null,
            address = null,
            note = null
        ).getOrThrow()

        repository.addEntry(ledgerId, EntryType.DUE, 15_000L, null, "Bill 1", 1_000L).getOrThrow()
        repository.addEntry(ledgerId, EntryType.DUE, 10_000L, null, "Bill 2", 2_000L).getOrThrow()

        val beforeEdit = repository.observeEntries(ledgerId).first()
        val bill2 = beforeEdit.first { it.note == "Bill 2" }

        // Convert Bill 2 from DUE 100 to PAYMENT 50
        repository.updateEntry(
            ledgerId = ledgerId,
            entryId = bill2.id,
            newType = EntryType.PAYMENT,
            newAmountPaisa = 5_000L,
            newExpression = "25+25",
            newNote = "Paid part",
            newDateMillis = 3_000L
        ).getOrThrow()

        var ledger = repository.observeLedger(ledgerId).first()!!
        assertEquals(15_000L, ledger.totalDueAddedPaisa)
        assertEquals(5_000L, ledger.totalPaidPaisa)
        assertEquals(10_000L, ledger.currentBalancePaisa)
        assertEquals(2, repository.observeEntries(ledgerId).first().size)

        // Delete the payment; Bill 1 must remain intact and deleted snapshot returned for Undo
        val deletedSnapshot = repository.deleteEntry(ledgerId, bill2.id).getOrThrow()
        assertNotNull(deletedSnapshot)
        assertEquals(bill2.id, deletedSnapshot!!.id)
        assertEquals("Paid part", deletedSnapshot.note)
        assertEquals("25+25", deletedSnapshot.expression)

        val afterDelete = repository.observeEntries(ledgerId).first()
        assertEquals(1, afterDelete.size)
        assertEquals("Bill 1", afterDelete[0].note)

        ledger = repository.observeLedger(ledgerId).first()!!
        assertEquals(15_000L, ledger.totalDueAddedPaisa)
        assertEquals(0L, ledger.totalPaidPaisa)
        assertEquals(15_000L, ledger.currentBalancePaisa)

        // Restore via Undo must bring back exact entry & recalculate SQL totals
        repository.restoreEntry(deletedSnapshot).getOrThrow()
        val afterRestore = repository.observeEntries(ledgerId).first()
        assertEquals(2, afterRestore.size)
        val restored = afterRestore.first { it.id == bill2.id }
        assertEquals("Paid part", restored.note)
        assertEquals("25+25", restored.expression)
        assertEquals(EntryType.PAYMENT, restored.type)

        ledger = repository.observeLedger(ledgerId).first()!!
        assertEquals(15_000L, ledger.totalDueAddedPaisa)
        assertEquals(5_000L, ledger.totalPaidPaisa)
        assertEquals(10_000L, ledger.currentBalancePaisa)

        // Restoring into a missing ledger must fail cleanly
        assertTrue(repository.restoreEntry(deletedSnapshot.copy(ledgerId = "missing")).isFailure)
    }

    @Test
    fun `updateEntry and deleteEntry enforce ledger ownership`() = runTest {
        val ledgerA = repository.createLedger("A", LedgerCategory.SHOP, 0L, null, null, null).getOrThrow()
        val ledgerB = repository.createLedger("B", LedgerCategory.SHOP, 0L, null, null, null).getOrThrow()

        repository.addEntry(ledgerA, EntryType.DUE, 10_000L, null, "Belongs to A", 1_000L).getOrThrow()
        val entryA = repository.observeEntries(ledgerA).first().single()

        // Updating entryA via ledgerB must fail
        val updateResult = repository.updateEntry(
            ledgerId = ledgerB,
            entryId = entryA.id,
            newType = EntryType.PAYMENT,
            newAmountPaisa = 1_000L,
            newExpression = null,
            newNote = "Tampered",
            newDateMillis = 2_000L
        )
        assertTrue(updateResult.isFailure)

        // Deleting entryA via ledgerB must NOT delete entryA
        repository.deleteEntry(ledgerB, entryA.id).getOrThrow()

        val stillInA = repository.observeEntries(ledgerA).first()
        assertEquals(1, stillInA.size)
        assertEquals(10_000L, stillInA[0].amountPaisa)
        assertEquals("Belongs to A", stillInA[0].note)
    }

    @Test
    fun `deleting a ledger cascades only to its own entries`() = runTest {
        val ledgerA = repository.createLedger("A", LedgerCategory.SHOP, 0L, null, null, null).getOrThrow()
        val ledgerB = repository.createLedger("B", LedgerCategory.SHOP, 0L, null, null, null).getOrThrow()

        repository.addEntry(ledgerA, EntryType.DUE, 5_000L, null, "A1", 1_000L).getOrThrow()
        repository.addEntry(ledgerB, EntryType.DUE, 7_000L, null, "B1", 1_000L).getOrThrow()

        repository.deleteLedger(ledgerA).getOrThrow()

        assertNull(repository.observeLedger(ledgerA).first())
        assertTrue(database.dueBookDao().getEntriesForLedger(ledgerA).isEmpty())

        assertNotNull(repository.observeLedger(ledgerB).first())
        assertEquals(1, repository.observeEntries(ledgerB).first().size)
    }

    @Test
    fun `validation blocks invalid names, negative opening due, zero amounts, and total overflow`() = runTest {
        assertTrue(repository.createLedger("   ", LedgerCategory.SHOP, 0L, null, null, null).isFailure)
        assertTrue(repository.createLedger("Valid", LedgerCategory.SHOP, -1L, null, null, null).isFailure)

        val ledgerId = repository.createLedger("Limit Test", LedgerCategory.OTHER, 0L, null, null, null).getOrThrow()
        assertTrue(repository.addEntry(ledgerId, EntryType.DUE, 0L, null, null, 1_000L).isFailure)
        assertTrue(repository.addEntry(ledgerId, EntryType.DUE, -500L, null, null, 1_000L).isFailure)
        assertTrue(
            repository.addEntry(
                ledgerId,
                EntryType.DUE,
                Money.MAX_SINGLE_AMOUNT_PAISA + 1L,
                null,
                null,
                1_000L
            ).isFailure
        )

        // Fill up to MAX_TOTAL_AMOUNT_PAISA (10 * MAX_SINGLE_AMOUNT_PAISA)
        repeat(10) { idx ->
            assertTrue(
                repository.addEntry(
                    ledgerId,
                    EntryType.DUE,
                    Money.MAX_SINGLE_AMOUNT_PAISA,
                    null,
                    "Chunk $idx",
                    1_000L + idx
                ).isSuccess
            )
        }
        // One more paisa must roll back transaction and fail
        assertTrue(repository.addEntry(ledgerId, EntryType.DUE, 1L, null, "Overflow", 2_000L).isFailure)

        val entries = repository.observeEntries(ledgerId).first()
        assertEquals(10, entries.size)
        val ledger = repository.observeLedger(ledgerId).first()!!
        assertEquals(Money.MAX_TOTAL_AMOUNT_PAISA, ledger.totalDueAddedPaisa)
    }

    @Test
    fun `backup serializer round-trips normalized schema and restores exact SQL totals`() = runTest {
        val profile = ProfileEntity(
            displayName = "Hamza Store",
            bio = "Daily dues",
            themeMode = ThemeMode.DARK,
            sortOrder = SortOrder.NAME_ASC
        )
        val ledgers = listOf(
            LedgerEntity(
                id = "l1",
                name = "Rahim Grocery",
                category = LedgerCategory.SHOP,
                phone = "01711000000",
                openingDuePaisa = 25_050L,
                createdAtMillis = 1_000L,
                updatedAtMillis = 2_000L
            )
        )
        val entries = listOf(
            LedgerEntryEntity(
                id = "e1",
                ledgerId = "l1",
                type = EntryType.DUE,
                amountPaisa = 19_500L,
                expression = "120+45+30",
                note = "Rice and oil",
                entryDateMillis = 1_500L,
                createdAtMillis = 1_500L,
                updatedAtMillis = 1_500L
            ),
            LedgerEntryEntity(
                id = "e2",
                ledgerId = "l1",
                type = EntryType.PAYMENT,
                amountPaisa = 10_000L,
                note = "Cash",
                entryDateMillis = 1_600L,
                createdAtMillis = 1_600L,
                updatedAtMillis = 1_600L
            ),
            LedgerEntryEntity(
                id = "orphan",
                ledgerId = "missing_ledger",
                type = EntryType.DUE,
                amountPaisa = 5_000L,
                entryDateMillis = 1_700L,
                createdAtMillis = 1_700L,
                updatedAtMillis = 1_700L
            )
        )

        val json = BackupSerializer.serialize(profile, ledgers, entries, updatedAtMillis = 5_000L)
        assertTrue(!json.contains("totalDueAdded"))
        assertTrue(!json.contains("totalPaid"))

        repository.restoreFromBackupJson(json).getOrThrow()

        val restoredProfile = repository.observeProfile().first()
        assertEquals("Hamza Store", restoredProfile.displayName)
        assertEquals(ThemeMode.DARK, restoredProfile.themeMode)

        val restoredEntries = repository.observeEntries("l1").first()
        assertEquals(2, restoredEntries.size) // orphan dropped

        val restoredLedger = repository.observeLedger("l1").first()!!
        assertEquals(25_050L, restoredLedger.openingDuePaisa)
        assertEquals(19_500L, restoredLedger.totalDueAddedPaisa)
        assertEquals(10_000L, restoredLedger.totalPaidPaisa)
        assertEquals(34_550L, restoredLedger.currentBalancePaisa)
    }
}
