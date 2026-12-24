package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DueBookRepository
import com.example.model.EntryFilter
import com.example.model.EntryType
import com.example.model.Ledger
import com.example.model.LedgerCategory
import com.example.model.LedgerEntry
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
    private val currentUserId: String,
    private val ledgerId: String
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(EntryFilter.ALL)
    val selectedFilter: StateFlow<EntryFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val ledgerState: StateFlow<UiState<Ledger?>> = repository.observeLedger(currentUserId, ledgerId)
        .map<Ledger?, UiState<Ledger?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ledger $ledgerId", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load account."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val entriesState: StateFlow<UiState<List<LedgerEntry>>> =
        repository.observeEntries(currentUserId, ledgerId)
            .map<List<LedgerEntry>, UiState<List<LedgerEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing entries for $ledgerId", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load entries."))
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
                userId = currentUserId,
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
                userId = currentUserId,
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
            val result = repository.deleteEntry(currentUserId, ledgerId, entryId)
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
        currency: String,
        openingDue: Double,
        phone: String?,
        note: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateLedger(
                userId = currentUserId,
                ledgerId = ledgerId,
                name = name,
                category = category,
                currency = currency,
                openingDue = openingDue,
                phone = phone,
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
            val result = repository.deleteLedger(currentUserId, ledgerId)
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
        const val TAG = "LedgerDetailVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
