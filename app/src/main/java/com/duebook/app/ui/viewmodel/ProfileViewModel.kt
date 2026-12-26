package com.duebook.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duebook.app.auth.GoogleAccountInfo
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.BackupState
import com.duebook.app.model.DriveBackupSummary
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.model.UserProfile
import com.duebook.app.ui.components.DueBookNotifier
import com.duebook.app.ui.components.NotificationTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: DueBookRepository,
    private val notifier: DueBookNotifier = DueBookNotifier.shared
) : ViewModel() {

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    val profile: StateFlow<UserProfile> = repository.observeProfile()
        .onEach { _profileLoaded.value = true }
        .catch {
            _profileLoaded.value = true
            emit(UserProfile())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserProfile()
        )

    val backupState: StateFlow<BackupState> = repository.backupState

    private val _pendingRestore = MutableStateFlow<DriveBackupSummary?>(null)
    val pendingRestore: StateFlow<DriveBackupSummary?> = _pendingRestore.asStateFlow()

    private val _isCheckingDrive = MutableStateFlow(false)
    val isCheckingDrive: StateFlow<Boolean> = _isCheckingDrive.asStateFlow()

    fun showMessage(text: String, tone: NotificationTone = NotificationTone.Info) {
        notifier.show(text, tone)
    }

    fun dismissRestoreDialog(uploadLocalInstead: Boolean = false) {
        _pendingRestore.value = null
        if (uploadLocalInstead) {
            backupNow()
        }
    }

    fun saveProfileDetails(displayName: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName = displayName, bio = bio)
            notifier.success("Profile saved")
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

    fun saveAvatar(uri: Uri) {
        viewModelScope.launch {
            val result = repository.saveCustomAvatar(uri)
            result.fold(
                onSuccess = { notifier.success("Profile photo updated") },
                onFailure = { e -> notifier.error(e.localizedMessage ?: "Could not save photo.") }
            )
        }
    }

    fun removeCustomAvatar() {
        viewModelScope.launch {
            repository.clearCustomAvatar()
            notifier.info("Custom photo removed")
        }
    }

    fun onGoogleAuthorized(accessToken: String, accountInfo: GoogleAccountInfo?) {
        viewModelScope.launch {
            val resolvedEmail = accountInfo?.email?.takeIf { it.isNotBlank() }
                ?: profile.value.googleEmail.takeIf { it.isNotBlank() }
            if (resolvedEmail == null) {
                notifier.error("Could not fetch your Google account email. Please try again.")
                return@launch
            }
            val resolvedName = accountInfo?.name.orEmpty().ifBlank { profile.value.googleName }
            val resolvedPhoto = accountInfo?.photoUrl ?: profile.value.googlePhotoUrl

            repository.saveConnectedGoogleAccount(
                email = resolvedEmail,
                name = resolvedName,
                photoUrl = resolvedPhoto
            )

            _isCheckingDrive.value = true
            val summaryResult = repository.fetchDriveBackupSummary(accessTokenOverride = accessToken)
            _isCheckingDrive.value = false

            summaryResult.fold(
                onSuccess = { summary ->
                    if (summary != null) {
                        _pendingRestore.value = summary
                    } else if (repository.hasLocalData()) {
                        val backupResult = repository.backupToDrive(
                            accessTokenOverride = accessToken,
                            accountEmail = resolvedEmail
                        )
                        backupResult.fold(
                            onSuccess = { notifier.success("Google Drive connected & backed up") },
                            onFailure = { e -> notifier.warning(e.localizedMessage ?: "Connected, backup queued.") }
                        )
                    } else {
                        notifier.success("Google Drive connected — auto-backup is active")
                    }
                },
                onFailure = { e ->
                    notifier.warning(e.localizedMessage ?: "Connected, could not check Drive backup.")
                }
            )
        }
    }

    fun backupNow(accessTokenOverride: String? = null) {
        viewModelScope.launch {
            val result = repository.backupToDrive(accessTokenOverride = accessTokenOverride)
            result.fold(
                onSuccess = { notifier.success("Backed up to Google Drive") },
                onFailure = { e -> notifier.error(e.localizedMessage ?: "Backup failed. Try again.") }
            )
        }
    }

    fun checkForRestore(accessTokenOverride: String? = null) {
        viewModelScope.launch {
            _isCheckingDrive.value = true
            val result = repository.fetchDriveBackupSummary(accessTokenOverride = accessTokenOverride)
            _isCheckingDrive.value = false
            result.fold(
                onSuccess = { summary ->
                    if (summary != null) {
                        _pendingRestore.value = summary
                    } else {
                        notifier.info("No backup found on Google Drive yet.")
                    }
                },
                onFailure = { e ->
                    notifier.error(e.localizedMessage ?: "Could not check Google Drive.")
                }
            )
        }
    }

    fun confirmRestore(rawJson: String) {
        viewModelScope.launch {
            _pendingRestore.value = null
            val result = repository.restoreFromBackupJson(rawJson)
            result.fold(
                onSuccess = { notifier.success("Data restored from Google Drive") },
                onFailure = { e -> notifier.error(e.localizedMessage ?: "Restore failed.") }
            )
        }
    }

    fun disconnectGoogle() {
        viewModelScope.launch {
            repository.disconnectGoogleAccount()
            notifier.info("Disconnected. Your local data stays on this device.")
        }
    }
}
