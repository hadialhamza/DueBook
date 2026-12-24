package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DueBookRepository
import com.example.model.DEFAULT_CURRENCY
import com.example.model.Ledger
import com.example.model.LedgerCategory
import com.example.model.LedgerFilter
import com.example.model.UiState
import com.example.model.UserSettings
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

class HomeViewModel(
    private val repository: DueBookRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LedgerFilter.ALL)
    val selectedFilter: StateFlow<LedgerFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val userSettings: StateFlow<UserSettings> = repository.observeUserSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user settings", firestoreError ?: error)
            emit(UserSettings(userId = currentUserId, defaultCurrency = DEFAULT_CURRENCY))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSettings(userId = currentUserId, defaultCurrency = DEFAULT_CURRENCY)
        )

    val ledgersState: StateFlow<UiState<List<Ledger>>> = repository.observeLedgers(currentUserId)
        .map<List<Ledger>, UiState<List<Ledger>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ledgers", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load your ledgers."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun onSearchQueryChanged(value: String) {
        _searchQuery.value = value
    }

    fun onFilterSelected(filter: LedgerFilter) {
        _selectedFilter.value = filter
    }

    fun clearMessage() {
        _message.value = null
    }

    fun updateDefaultCurrency(currency: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateDefaultCurrency(currentUserId, currency)
            _isSaving.value = false
            result.fold(
                onSuccess = { _message.value = "Default currency updated to $currency" },
                onFailure = { e -> _message.value = e.localizedMessage ?: "Could not update currency." }
            )
        }
    }

    fun createLedger(
        name: String,
        category: LedgerCategory,
        currency: String,
        openingDue: Double,
        phone: String?,
        note: String?,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createLedger(
                userId = currentUserId,
                name = name,
                category = category,
                currency = currency,
                openingDue = openingDue,
                phone = phone,
                note = note
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { id ->
                    _message.value = "Account created"
                    onCreated(id)
                },
                onFailure = { e ->
                    _message.value = e.localizedMessage ?: "Failed to create account."
                }
            )
        }
    }

    private companion object {
        const val TAG = "HomeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
