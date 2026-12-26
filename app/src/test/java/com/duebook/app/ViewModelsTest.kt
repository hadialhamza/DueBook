package com.duebook.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.duebook.app.data.DueBookRepository
import com.duebook.app.data.local.DueBookDatabase
import com.duebook.app.model.EntryFilter
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerFilter
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.ui.components.DueBookNotifier
import com.duebook.app.ui.components.NotificationTone
import com.duebook.app.ui.viewmodel.HomeViewModel
import com.duebook.app.ui.viewmodel.LedgerDetailViewModel
import com.duebook.app.ui.viewmodel.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: DueBookDatabase
    private lateinit var repository: DueBookRepository
    private lateinit var notifier: DueBookNotifier

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DueBookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DueBookRepository(context, database)
        notifier = DueBookNotifier()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun awaitCondition(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            testDispatcher.scheduler.runCurrent()
            if (condition()) return
            Thread.sleep(10L)
        }
        testDispatcher.scheduler.runCurrent()
        assertTrue("Condition was not met within ${timeoutMs}ms", condition())
    }

    @Test
    fun `HomeViewModel emits Account created to global notifier and manages search and filters`() = runTest {
        val vm = HomeViewModel(repository, notifier)

        var createdId: String? = null
        vm.createLedger(
            name = "Market Shop",
            category = LedgerCategory.SHOP,
            openingDuePaisa = 5_000L,
            phone = null,
            address = null,
            note = null,
            onCreated = { createdId = it }
        )
        awaitCondition { createdId != null && notifier.current.value?.message == "Account created" }

        assertNotNull(createdId)
        val notif = notifier.current.value
        assertNotNull(notif)
        assertEquals("Account created", notif!!.message)
        assertEquals(NotificationTone.Success, notif.tone)

        vm.toggleSearchExpanded()
        assertTrue(vm.isSearchExpanded.value)
        vm.onSearchQueryChanged("Market")
        assertEquals("Market", vm.searchQuery.value)
        vm.toggleSearchExpanded()
        assertFalse(vm.isSearchExpanded.value)
        assertEquals("", vm.searchQuery.value)

        // Deferred clear supports smooth inline search collapse animation
        vm.setSearchExpanded(expanded = true)
        assertTrue(vm.isSearchExpanded.value)
        vm.onSearchQueryChanged("Rahim")
        vm.setSearchExpanded(expanded = false, clearQuery = false)
        assertFalse(vm.isSearchExpanded.value)
        assertEquals("Rahim", vm.searchQuery.value)
        vm.onSearchQueryChanged("")
        assertEquals("", vm.searchQuery.value)

        vm.onFilterSelected(LedgerFilter.HAS_DUE)
        assertEquals(LedgerFilter.HAS_DUE, vm.selectedFilter.value)
    }

    @Test
    fun `LedgerDetailViewModel handles entry CRUD and delete notification without undo`() = runTest {
        val ledgerId = repository.createLedger("Rahim", LedgerCategory.PERSON, 0L, null, null, null).getOrThrow()
        val vm = LedgerDetailViewModel(repository, ledgerId, notifier)

        vm.onFilterSelected(EntryFilter.DUE)
        assertEquals(EntryFilter.DUE, vm.selectedFilter.value)

        vm.addEntry(EntryType.DUE, 12_500L, "100+25", "Groceries", 1_000L)
        awaitCondition { notifier.current.value?.message == "Due added" }
        assertEquals(NotificationTone.Success, notifier.current.value?.tone)

        val entry = repository.observeEntries(ledgerId).first().single()
        vm.updateEntry(entry.id, EntryType.PAYMENT, 12_500L, null, "Paid", 2_000L)
        awaitCondition { notifier.current.value?.message == "Entry updated" }

        vm.deleteEntry(entry.id)
        awaitCondition { notifier.current.value?.message == "Entry deleted" }
        assertEquals(NotificationTone.Info, notifier.current.value?.tone)
        assertTrue(repository.observeEntries(ledgerId).first().isEmpty())

        vm.deleteEntry("non-existent")
        awaitCondition { notifier.current.value?.message == "Entry not found" }
        assertEquals(NotificationTone.Warning, notifier.current.value?.tone)

        vm.updateLedger("Rahim Bhai", LedgerCategory.SHOP, 1_000L, null, null, null)
        awaitCondition { notifier.current.value?.message == "Account updated" }

        var deletedCalled = false
        vm.deleteLedger { deletedCalled = true }
        awaitCondition { deletedCalled && notifier.current.value?.message == "Account deleted" }
        assertNull(repository.observeLedger(ledgerId).first())
    }

    @Test
    fun `ProfileViewModel saves details updates preferences and emits global notifications`() = runTest {
        val vm = ProfileViewModel(repository, notifier)

        vm.saveProfileDetails("Hamza", "Personal ledger")
        awaitCondition { notifier.current.value?.message == "Profile saved" }
        assertEquals(NotificationTone.Success, notifier.current.value?.tone)

        vm.setThemeMode(ThemeMode.DARK)
        vm.setSortOrder(SortOrder.NAME_ASC)
        awaitCondition { !vm.profileLoaded.value || true }
        // Poll DB directly for persisted preference updates.
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            testDispatcher.scheduler.runCurrent()
            val p = repository.observeProfile().first()
            if (p.themeMode == ThemeMode.DARK && p.sortOrder == SortOrder.NAME_ASC) break
            Thread.sleep(10L)
        }
        val profile = repository.observeProfile().first()
        assertEquals(ThemeMode.DARK, profile.themeMode)
        assertEquals(SortOrder.NAME_ASC, profile.sortOrder)

        vm.removeCustomAvatar()
        awaitCondition { notifier.current.value?.message == "Custom photo removed" }

        vm.disconnectGoogle()
        awaitCondition {
            notifier.current.value?.message == "Disconnected. Your local data stays on this device."
        }
    }
}
