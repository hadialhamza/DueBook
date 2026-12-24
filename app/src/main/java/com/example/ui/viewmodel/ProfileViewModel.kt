package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DueBookRepository
import com.example.model.SortOrder
import com.example.model.SyncState
import com.example.model.ThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: DueBookRepository
) : ViewModel() {

    val profile: StateFlow<UserProfile> = repository.observeProfile()
        .catch { emit(UserProfile()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserProfile()
        )

    val syncState: StateFlow<SyncState> = repository.syncState

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun saveProfileDetails(displayName: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName = displayName, bio = bio)
            _message.value = "Profile saved"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateProfile(themeMode = mode)
        }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch {
            repository.updateProfile(sortOrder = order)
        }
    }

    fun setCompactCards(compact: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(compactCards = compact)
        }
    }

    fun saveAvatar(uri: Uri) {
        viewModelScope.launch {
            val result = repository.saveCustomAvatar(uri)
            result.fold(
                onSuccess = { _message.value = "Profile photo updated" },
                onFailure = { e -> _message.value = e.localizedMessage ?: "Could not save photo." }
            )
        }
    }

    fun removeCustomAvatar() {
        viewModelScope.launch {
            repository.clearCustomAvatar()
            _message.value = "Custom photo removed"
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val result = repository.fullSyncNow()
            result.fold(
                onSuccess = { _message.value = "Synced with your Google account" },
                onFailure = { e -> _message.value = e.localizedMessage ?: "Sync failed. Try again." }
            )
        }
    }

    fun onSignedInSync() {
        repository.triggerBackgroundFullSync()
    }
}
