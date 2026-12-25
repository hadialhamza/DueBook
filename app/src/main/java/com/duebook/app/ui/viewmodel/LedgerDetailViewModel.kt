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

class LedgerDetailViewModel(
    private val repository: DueBookRepository,
    private val ledgerId: String
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(EntryFilter.ALL)
    val selectedFilter: StateFlow<EntryFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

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

    fun clearMessage() {
        _message.value = null
    }

    fun addEntry(
        type: EntryType,
        amount: Double,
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
                amount = amount,
                expression = expression,
                note = note,
                entryDateMillis = entryDateMillis
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _message.value = if (type == EntryType.DUE) "Due added" else "Payment recorded"
                    onComplete()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Failed to save entry."
                }
            )
        }
    }

    fun updateEntry(
        entryId: String,
        newType: EntryType,
        newAmount: Double,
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
                newAmount = newAmount,
                newExpression = newExpression,
                newNote = newNote,
                newDateMillis = newDateMillis
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _message.value = "Entry updated"
                    onComplete()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Failed to update entry."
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
                onSuccess = {
                    _message.value = "Entry deleted"
                    onComplete()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Failed to delete entry."
                }
            )
        }
    }

    fun updateLedger(
        name: String,
        category: LedgerCategory,
        openingDue: Double,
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
                openingDue = openingDue,
                phone = phone,
                address = address,
                note = note
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _message.value = "Account updated"
                    onComplete()
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Failed to update account."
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
                    _message.value = e.localizedMessage ?: "Failed to delete account."
                }
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
