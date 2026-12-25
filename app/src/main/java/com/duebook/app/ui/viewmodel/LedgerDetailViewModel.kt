package com.duebook.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.EntryFilter
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class SnackbarEvent(
    val id: Long,
    val message: String,
    val actionLabel: String? = null,
    val isUndoDelete: Boolean = false
)

class LedgerDetailViewModel(
    private val repository: DueBookRepository,
    private val ledgerId: String
) : ViewModel() {

    private val eventIdCounter = AtomicLong(0L)
    private var lastDeletedEntry: LedgerEntry? = null

    private val _selectedFilter = MutableStateFlow(EntryFilter.ALL)
    val selectedFilter: StateFlow<EntryFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarEvent = MutableStateFlow<SnackbarEvent?>(null)
    val snackbarEvent: StateFlow<SnackbarEvent?> = _snackbarEvent.asStateFlow()

    val ledgerState: StateFlow<UiState<Ledger?>> = repository.observeLedger(ledgerId)
        .map<Ledger?, UiState<Ledger?>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(error.localizedMessage ?: "Failed to load account."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val entriesState: StateFlow<UiState<List<LedgerEntry>>> =
        repository.observeEntries(ledgerId)
            .map<List<LedgerEntry>, UiState<List<LedgerEntry>>> { UiState.Success(it) }
            .catch { error ->
                emit(UiState.Error(error.localizedMessage ?: "Failed to load entries."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun onFilterSelected(filter: EntryFilter) {
        _selectedFilter.value = filter
    }

    fun showMessage(text: String) {
        _snackbarEvent.value = SnackbarEvent(
            id = eventIdCounter.incrementAndGet(),
            message = text
        )
    }

    fun clearSnackbarEvent() {
        _snackbarEvent.value = null
    }

    fun addEntry(
        type: EntryType,
        amountPaisa: Long,
        expression: String?,
        note: String?,
        entryDateMillis: Long,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addEntry(
                ledgerId = ledgerId,
                type = type,
                amountPaisa = amountPaisa,
                expression = expression,
                note = note,
                entryDateMillis = entryDateMillis
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    showMessage(if (type == EntryType.DUE) "Due added" else "Payment recorded")
                    onComplete()
                },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Failed to save entry.")
                }
            )
        }
    }

    fun updateEntry(
        entryId: String,
        newType: EntryType,
        newAmountPaisa: Long,
        newExpression: String?,
        newNote: String?,
        newDateMillis: Long,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateEntry(
                ledgerId = ledgerId,
                entryId = entryId,
                newType = newType,
                newAmountPaisa = newAmountPaisa,
                newExpression = newExpression,
                newNote = newNote,
                newDateMillis = newDateMillis
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    showMessage("Entry updated")
                    onComplete()
                },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Failed to update entry.")
                }
            )
        }
    }

    fun deleteEntry(entryId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteEntry(ledgerId, entryId)
            _isSaving.value = false
            result.fold(
                onSuccess = { deleted ->
                    if (deleted != null) {
                        lastDeletedEntry = deleted
                        _snackbarEvent.value = SnackbarEvent(
                            id = eventIdCounter.incrementAndGet(),
                            message = "Entry deleted",
                            actionLabel = "UNDO",
                            isUndoDelete = true
                        )
                    } else {
                        showMessage("Entry not found")
                    }
                    onComplete()
                },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Failed to delete entry.")
                }
            )
        }
    }

    fun undoDeleteEntry() {
        val snapshot = lastDeletedEntry ?: return
        lastDeletedEntry = null
        viewModelScope.launch {
            val result = repository.restoreEntry(snapshot)
            result.fold(
                onSuccess = { showMessage("Entry restored") },
                onFailure = { e -> showMessage(e.localizedMessage ?: "Failed to restore entry.") }
            )
        }
    }

    fun updateLedger(
        name: String,
        category: LedgerCategory,
        openingDuePaisa: Long,
        phone: String?,
        address: String?,
        note: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateLedger(
                ledgerId = ledgerId,
                name = name,
                category = category,
                openingDuePaisa = openingDuePaisa,
                phone = phone,
                address = address,
                note = note
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    showMessage("Account updated")
                    onComplete()
                },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Failed to update account.")
                }
            )
        }
    }

    fun deleteLedger(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteLedger(ledgerId)
            _isSaving.value = false
            result.fold(
                onSuccess = { onDeleted() },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Failed to delete account.")
                }
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
