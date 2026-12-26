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
import com.duebook.app.ui.components.DueBookNotifier
import com.duebook.app.ui.components.NotificationTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LedgerDetailViewModel(
    private val repository: DueBookRepository,
    private val ledgerId: String,
    private val notifier: DueBookNotifier = DueBookNotifier.shared
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(EntryFilter.ALL)
    val selectedFilter: StateFlow<EntryFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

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

    fun showMessage(text: String, tone: NotificationTone = NotificationTone.Info) {
        notifier.show(text, tone)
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
                    notifier.success(if (type == EntryType.DUE) "Due added" else "Payment recorded")
                    onComplete()
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Failed to save entry.")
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
                    notifier.success("Entry updated")
                    onComplete()
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Failed to update entry.")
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
                    if (deleted) {
                        notifier.info("Entry deleted")
                    } else {
                        notifier.warning("Entry not found")
                    }
                    onComplete()
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Failed to delete entry.")
                }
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
                    notifier.success("Account updated")
                    onComplete()
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Failed to update account.")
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
                onSuccess = {
                    notifier.info("Account deleted")
                    onDeleted()
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Failed to delete account.")
                }
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
