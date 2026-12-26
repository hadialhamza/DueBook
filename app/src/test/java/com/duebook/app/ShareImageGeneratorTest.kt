package com.duebook.app

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerEntry
import com.duebook.app.util.ShareImageGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShareImageGeneratorTest {

    private lateinit var context: Context
    private lateinit var sharedDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sharedDir = File(context.cacheDir, "shared")
        sharedDir.deleteRecursively()
    }

    @Test
    fun `generates valid PNG statement for due settled and advance states and keeps only one file`() {
        val entries = listOf(
            LedgerEntry(
                id = "e1",
                ledgerId = "l1",
                type = EntryType.DUE,
                amountPaisa = 50_000L,
                entryDateMillis = 1_760_000_000_000L,
                createdAtMillis = 1_760_000_000_000L
            ),
            LedgerEntry(
                id = "e2",
                ledgerId = "l1",
                type = EntryType.PAYMENT,
                amountPaisa = 20_000L,
                entryDateMillis = 1_760_086_400_000L,
                createdAtMillis = 1_760_086_400_000L
            )
        )

        val dueLedger = Ledger(
            id = "l1",
            name = "Corner Grocery & General Store",
            category = LedgerCategory.SHOP,
            phone = "01700000000",
            address = "House 12, Market Road, Dhaka",
            openingDuePaisa = 10_000L,
            totalDueAddedPaisa = 50_000L,
            totalPaidPaisa = 20_000L,
            createdAtMillis = 1_759_900_000_000L
        )

        val dueFile = ShareImageGenerator.generateStatementFile(
            context = context,
            ledger = dueLedger,
            entries = entries,
            sharedByName = "Hamza"
        )
        assertTrue(dueFile.exists())
        assertEquals(sharedDir.absolutePath, dueFile.parentFile?.absolutePath)
        assertEquals(1, sharedDir.listFiles()?.size)

        val dueBitmap = BitmapFactory.decodeFile(dueFile.absolutePath)
        assertNotNull(dueBitmap)
        assertEquals(1080, dueBitmap.width)
        assertTrue(dueBitmap.height > 600)
        dueBitmap.recycle()

        // Settled state replaces the previous PNG cleanly.
        val settledLedger = dueLedger.copy(totalPaidPaisa = 60_000L)
        val settledFile = ShareImageGenerator.generateStatementFile(
            context = context,
            ledger = settledLedger,
            entries = entries
        )
        assertTrue(settledFile.exists())
        assertEquals(1, sharedDir.listFiles()?.size)
        val settledBitmap = BitmapFactory.decodeFile(settledFile.absolutePath)
        assertNotNull(settledBitmap)
        assertEquals(1080, settledBitmap.width)
        settledBitmap.recycle()

        // Advance state also generates a valid PNG without keeping stale files.
        val advanceLedger = dueLedger.copy(totalPaidPaisa = 75_000L)
        val advanceFile = ShareImageGenerator.generateStatementFile(
            context = context,
            ledger = advanceLedger,
            entries = emptyList()
        )
        assertTrue(advanceFile.exists())
        val files = sharedDir.listFiles()!!
        assertEquals(1, files.size)
        val advBitmap = BitmapFactory.decodeFile(files.single().absolutePath)
        assertNotNull(advBitmap)
        assertEquals(1080, advBitmap.width)
        advBitmap.recycle()
    }

    @Test
    fun `cleanupExpired deletes only stale temporary share PNGs`() {
        sharedDir.mkdirs()
        val oldFile = File(sharedDir, "duebook_statement_100.png").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            setLastModified(System.currentTimeMillis() - 120_000L)
        }
        val freshFile = File(sharedDir, "duebook_statement_200.png").apply {
            writeBytes(byteArrayOf(4, 5, 6))
            setLastModified(System.currentTimeMillis())
        }

        ShareImageGenerator.cleanupExpired(context, maxAgeMillis = 60_000L)

        assertFalse(oldFile.exists())
        assertTrue(freshFile.exists())
    }
}
