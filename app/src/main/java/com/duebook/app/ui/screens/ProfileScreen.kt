package com.duebook.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duebook.app.R
import com.duebook.app.auth.DriveAuthOutcome
import com.duebook.app.auth.GoogleDriveAuthHelper
import com.duebook.app.model.BackupState
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.ui.components.AppIcons
import com.duebook.app.ui.components.DueBookSnackbarHost
import com.duebook.app.ui.components.ProfileAvatar
import com.duebook.app.ui.viewmodel.ProfileViewModel
import com.duebook.app.util.Formatters
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val profileLoaded by viewModel.profileLoaded.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val isCheckingDrive by viewModel.isCheckingDrive.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var nameInput by remember { mutableStateOf("") }
    var bioInput by remember { mutableStateOf("") }
    var initializedFields by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }

    // Wait until Room actually emits the stored profile before seeding editable inputs
    LaunchedEffect(profileLoaded, profile.displayName, profile.bio, profile.googleName) {
        if (profileLoaded && !initializedFields) {
            nameInput = profile.displayName.ifBlank { profile.googleName }
            bioInput = profile.bio
            initializedFields = true
        }
    }

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current)
        viewModel.clearMessage()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveAvatar(uri)
        }
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                val outcome = GoogleDriveAuthHelper.handleConsentResult(context, result.data)
                isConnecting = false
                when (outcome) {
                    is DriveAuthOutcome.Authorized -> {
                        viewModel.onGoogleAuthorized(outcome.accessToken, outcome.accountInfo)
                    }
                    is DriveAuthOutcome.Error -> viewModel.showMessage(outcome.message)
                    is DriveAuthOutcome.NeedsUserConsent -> viewModel.showMessage("Please try connecting again.")
                }
            }
        } else {
            isConnecting = false
        }
    }

    fun startGoogleConnect(accountEmail: String?) {
        isConnecting = true
        scope.launch {
            val outcome = GoogleDriveAuthHelper.authorize(
                context = context,
                accountEmail = accountEmail,
                fetchProfileIfAuthorized = true
            )
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    isConnecting = false
                    viewModel.onGoogleAuthorized(outcome.accessToken, outcome.accountInfo)
                }
                is DriveAuthOutcome.NeedsUserConsent -> {
                    try {
                        consentLauncher.launch(
                            IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                        )
                    } catch (_: Exception) {
                        isConnecting = false
                        viewModel.showMessage("Could not launch Google sign-in dialog.")
                    }
                }
                is DriveAuthOutcome.Error -> {
                    isConnecting = false
                    viewModel.showMessage(outcome.message)
                }
            }
        }
    }

    val hasCustomPhoto = remember(profile.customAvatarPath) {
        profile.customAvatarPath?.let { File(it).exists() } == true
    }

    val effectiveName = profile.displayName.ifBlank { profile.googleName }.ifBlank { "DueBook User" }
    val isBusy = isConnecting || isCheckingDrive || backupState is BackupState.BackingUp || backupState is BackupState.Restoring

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { DueBookSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.profile_and_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Profile Editor Card
                item(key = "profile_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ProfileAvatar(
                                    customAvatarPath = profile.customAvatarPath,
                                    googlePhotoUrl = profile.googlePhotoUrl,
                                    displayName = effectiveName,
                                    fallbackEmail = profile.googleEmail,
                                    fontSize = 26.sp,
                                    modifier = Modifier.size(68.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = effectiveName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile.bio.isNotBlank()) {
                                        Text(
                                            text = profile.bio,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = when {
                                            hasCustomPhoto -> "Using custom saved photo"
                                            !profile.googlePhotoUrl.isNullOrBlank() -> "Using Google profile photo"
                                            else -> "Tap below to choose a photo"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("change_photo_button")
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.PhotoCamera,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Change Photo", style = MaterialTheme.typography.labelLarge)
                                        }

                                        if (hasCustomPhoto) {
                                            TextButton(
                                                onClick = { viewModel.removeCustomAvatar() },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.textButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.error
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("remove_photo_button")
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.DeleteOutline,
                                                    contentDescription = "Remove custom photo",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Reset", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { if (it.length <= 50) nameInput = it },
                                label = { Text("Display Name") },
                                placeholder = { Text("Your name or shop name") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )

                            OutlinedTextField(
                                value = bioInput,
                                onValueChange = { if (it.length <= 100) bioInput = it },
                                label = { Text("Short note / bio (optional)") },
                                placeholder = { Text("e.g. Monthly household & shop tracker") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_bio_input")
                            )

                            Button(
                                onClick = { viewModel.saveProfileDetails(nameInput, bioInput) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Save Profile",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Customization Card (Theme, Sort Order, Compact Cards)
                item(key = "customization_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Appearance & Layout",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "App Theme",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val modeIcon = when (mode) {
                                            ThemeMode.SYSTEM -> AppIcons.BrightnessAuto
                                            ThemeMode.LIGHT -> AppIcons.LightMode
                                            ThemeMode.DARK -> AppIcons.DarkMode
                                        }
                                        FilterChip(
                                            selected = profile.themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) },
                                            label = { Text(mode.label) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = modeIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("theme_${mode.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Sort,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Default Account Sort",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SortOrder.entries.forEach { order ->
                                        val sortIcon = when (order) {
                                            SortOrder.HIGHEST_DUE -> AppIcons.TrendingUp
                                            SortOrder.RECENT -> AppIcons.Schedule
                                            SortOrder.NAME_ASC -> AppIcons.SortByAlpha
                                        }
                                        FilterChip(
                                            selected = profile.sortOrder == order,
                                            onClick = { viewModel.setSortOrder(order) },
                                            label = { Text(order.label) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = sortIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("sort_${order.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Compact account cards",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Show more shops and people on screen",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = profile.compactCards,
                                    onCheckedChange = viewModel::setCompactCards,
                                    modifier = Modifier.testTag("compact_cards_switch")
                                )
                            }
                        }
                    }
                }

                // Google Drive AppData Auto-Backup & Restore Card
                item(key = "google_drive_backup_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.CloudDone,
                                    contentDescription = null,
                                    tint = if (profile.isGoogleConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Google Drive Auto-Backup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (!profile.isGoogleConnected) {
                                Text(
                                    text = "Sign in with Google to automatically back up all accounts and entries to your private Drive app folder. Restore anytime on a new phone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { startGoogleConnect(accountEmail = null) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_sign_in_button")
                                ) {
                                    if (isConnecting || isCheckingDrive) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.sign_in_with_google),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = profile.googleEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val statusLine = when (val s = backupState) {
                                    is BackupState.BackingUp -> "Backing up to Google Drive…"
                                    is BackupState.Restoring -> "Restoring backup…"
                                    is BackupState.NeedsReconnect -> s.message
                                    is BackupState.Error -> "Backup paused: ${s.message}"
                                    is BackupState.Success -> {
                                        if (profile.hasPendingBackup) {
                                            "Auto-backup queued (last: ${Formatters.formatRelativeSync(s.syncedAtMillis)})"
                                        } else {
                                            "Auto-backup on • Last backup: ${Formatters.formatRelativeSync(s.syncedAtMillis)}"
                                        }
                                    }
                                    BackupState.Idle -> {
                                        if (profile.hasPendingBackup) {
                                            "Auto-backup queued (last: ${Formatters.formatRelativeSync(profile.lastSyncedMillis)})"
                                        } else {
                                            "Auto-backup on • Last backup: ${Formatters.formatRelativeSync(profile.lastSyncedMillis)}"
                                        }
                                    }
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (backupState is BackupState.NeedsReconnect) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )

                                if (backupState is BackupState.NeedsReconnect) {
                                    Button(
                                        onClick = { startGoogleConnect(accountEmail = profile.googleEmail) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("reconnect_drive_button")
                                    ) {
                                        Text(
                                            text = "Reconnect Google Drive",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.backupNow() },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("backup_now_button")
                                    ) {
                                        if (backupState is BackupState.BackingUp) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = AppIcons.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Back up now", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.checkForRestore() },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("restore_backup_button")
                                    ) {
                                        if (isCheckingDrive || backupState is BackupState.Restoring) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text("Restore", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.disconnectGoogle() },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Logout,
                                        contentDescription = "Disconnect Google Drive",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    pendingRestore?.let { summary ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestoreDialog(uploadLocalInstead = false) },
            title = { Text("Drive Backup Found") },
            text = {
                Text(
                    buildString {
                        append("Found a backup from ")
                        append(Formatters.formatRelativeSync(summary.updatedAtMillis))
                        append(" with ${summary.ledgerCount} account(s) and ${summary.entryCount} entry(ies).\n\n")
                        append("Restoring will replace current local data on this device.")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRestore(summary.rawJson) },
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text("Restore Backup")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissRestoreDialog(uploadLocalInstead = true) }
                ) {
                    Text("Keep Local")
                }
            }
        )
    }
}
