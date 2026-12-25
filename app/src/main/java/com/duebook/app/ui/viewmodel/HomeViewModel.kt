package com.duebook.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.BackupState
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.LedgerFilter
import com.duebook.app.model.UiState
import com.duebook.app.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: DueBookRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchExpanded = MutableStateFlow(false)
    val isSearchExpanded: StateFlow<Boolean> = _isSearchExpanded.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LedgerFilter.ALL)
    val selectedFilter: StateFlow<LedgerFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val backupState: StateFlow<BackupState> = repository.backupState

    val profile: StateFlow<UserProfile> = repository.observeProfile()
        .catch { emit(UserProfile()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile()
        )

    val ledgersState: StateFlow<UiState<List<Ledger>>> = repository.observeLedgers()
        .map<List<Ledger>, UiState<List<Ledger>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(error.localizedMessage ?: "Failed to load accounts."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun toggleSearchExpanded() {
        val next = !_isSearchExpanded.value
        _isSearchExpanded.value = next
        if (!next) _searchQuery.value = ""
    }

    fun onSearchQueryChanged(value: String) {
        _searchQuery.value = value
    }

    fun onFilterSelected(filter: LedgerFilter) {
        _selectedFilter.value = filter
    }

    fun clearMessage() {
        _message.value = null
    }

    fun createLedger(
        name: String,
        category: LedgerCategory,
        openingDuePaisa: Long,
        phone: String?,
        address: String?,
        note: String?,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createLedger(
                name = name,
                category = category,
                openingDuePaisa = openingDuePaisa,
                phone = phone,
                address = address,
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
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
