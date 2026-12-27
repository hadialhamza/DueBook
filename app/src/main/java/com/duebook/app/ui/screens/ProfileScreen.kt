package com.duebook.app.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.net.toUri
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duebook.app.BuildConfig
import com.duebook.app.R
import com.duebook.app.auth.DriveAuthOutcome
import com.duebook.app.auth.GoogleDriveAuthHelper
import com.duebook.app.model.BackupState
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.ui.components.AppIcons
import com.duebook.app.ui.components.DueBookButton
import com.duebook.app.ui.components.DueBookButtonVariant
import com.duebook.app.ui.components.DueBookCard
import com.duebook.app.ui.components.DueBookDialog
import com.duebook.app.ui.components.DueBookFilterPill
import com.duebook.app.ui.components.DueBookIconButton
import com.duebook.app.ui.components.DueBookTextField
import com.duebook.app.ui.components.NotificationTone
import com.duebook.app.ui.components.ProfileAvatar
import com.duebook.app.ui.components.dueBookGlass
import com.duebook.app.ui.components.pressBounceClickable
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.ui.viewmodel.ProfileViewModel
import com.duebook.app.util.Formatters
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import java.io.File

private const val RELEASES_URL = "https://github.com/hadialhamza/DueBook/releases/latest"
private const val PRIVACY_POLICY_URL = "https://hadialhamza.github.io/DueBook/privacy.html"

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val profileLoaded by viewModel.profileLoaded.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val isCheckingDrive by viewModel.isCheckingDrive.collectAsStateWithLifecycle()

    val hazeState = rememberHazeState()
    var nameInput by remember { mutableStateOf("") }
    var bioInput by remember { mutableStateOf("") }
    var initializedFields by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }

    val savedName = profile.displayName.ifBlank { profile.googleName }
    val savedBio = profile.bio
    LaunchedEffect(profileLoaded, savedName, savedBio) {
        if (profileLoaded && !initializedFields) {
            nameInput = savedName
            bioInput = savedBio
            initializedFields = true
        }
    }
    val hasUnsavedProfileChanges = initializedFields &&
        (nameInput.trim() != savedName.trim() || bioInput.trim() != savedBio.trim())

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
                    is DriveAuthOutcome.Error -> viewModel.showMessage(outcome.message, NotificationTone.Error)
                    is DriveAuthOutcome.NeedsUserConsent -> viewModel.showMessage("Please try connecting again.", NotificationTone.Warning)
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
                        viewModel.showMessage("Could not launch Google sign-in dialog.", NotificationTone.Error)
                    }
                }
                is DriveAuthOutcome.Error -> {
                    isConnecting = false
                    viewModel.showMessage(outcome.message, NotificationTone.Error)
                }
            }
        }
    }

    fun openExternalUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showMessage("No browser found to open this link.", NotificationTone.Error)
        }
    }

    val hasCustomPhoto = remember(profile.customAvatarPath) {
        profile.customAvatarPath?.let { File(it).exists() } == true
    }

    val effectiveName = profile.displayName.ifBlank { profile.googleName }.ifBlank { "DueBook User" }
    val isBusy = isConnecting || isCheckingDrive || backupState is BackupState.BackingUp || backupState is BackupState.Restoring
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarHeight = 56.dp

    Scaffold(
        containerColor = scheme.background
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = DueBookDimens.ContentMaxWidth)
                        .fillMaxSize()
                        .hazeSource(hazeState),
                    contentPadding = PaddingValues(
                        start = DueBookDimens.ScreenPadding,
                        end = DueBookDimens.ScreenPadding,
                        top = statusBarTop + topBarHeight + 12.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(DueBookDimens.SectionSpacing)
                ) {
                    // Profile Editor Card
                    item(key = "profile_card") {
                        DueBookCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(DueBookDimens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(DueBookDimens.SectionSpacing)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ProfileAvatar(
                                        customAvatarPath = profile.customAvatarPath,
                                        googlePhotoUrl = profile.googlePhotoUrl,
                                        displayName = effectiveName,
                                        fallbackEmail = profile.googleEmail,
                                        fontSize = 20.sp,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, scheme.outline, CircleShape)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = effectiveName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (profile.bio.isNotBlank()) {
                                            Text(
                                                text = profile.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = scheme.onSurfaceVariant,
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
                                            color = scheme.onSurfaceVariant
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier
                                                    .pressBounceClickable(scaleDown = 0.94f) {
                                                        photoPickerLauncher.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                    .padding(vertical = 4.dp)
                                                    .testTag("change_photo_button")
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Camera,
                                                    contentDescription = null,
                                                    tint = scheme.primary,
                                                    modifier = Modifier.size(DueBookDimens.IconSmall)
                                                )
                                                Text(
                                                    text = "Change Photo",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = scheme.primary
                                                )
                                            }

                                            if (hasCustomPhoto) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier
                                                        .pressBounceClickable(scaleDown = 0.94f) {
                                                            viewModel.removeCustomAvatar()
                                                        }
                                                        .padding(vertical = 4.dp)
                                                        .testTag("remove_photo_button")
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.Delete,
                                                        contentDescription = "Remove custom photo",
                                                        tint = scheme.error,
                                                        modifier = Modifier.size(DueBookDimens.IconSmall)
                                                    )
                                                    Text(
                                                        text = "Reset",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = scheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = scheme.outlineVariant)

                                DueBookTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    maxLength = 50,
                                    label = "Display Name",
                                    placeholder = "Your name or shop name",
                                    leadingIcon = AppIcons.AccountCircle,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    inputModifier = Modifier.testTag("profile_name_input")
                                )

                                DueBookTextField(
                                    value = bioInput,
                                    onValueChange = { bioInput = it },
                                    maxLength = 100,
                                    label = "Short note / bio (optional)",
                                    placeholder = "e.g. Monthly household & shop tracker",
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    inputModifier = Modifier.testTag("profile_bio_input")
                                )

                                DueBookButton(
                                    onClick = { viewModel.saveProfileDetails(nameInput, bioInput) },
                                    enabled = hasUnsavedProfileChanges,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_profile_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(DueBookDimens.IconSmall)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (hasUnsavedProfileChanges) "Save Changes" else "Saved",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Customization Card (Theme & Sort Order)
                    item(key = "customization_card") {
                        DueBookCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(DueBookDimens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(DueBookDimens.SectionSpacing)
                            ) {
                                Text(
                                    text = "Appearance & Layout",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "App Theme",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ThemeMode.entries.forEach { mode ->
                                            val modeIcon = when (mode) {
                                                ThemeMode.SYSTEM -> AppIcons.ThemeSystem
                                                ThemeMode.LIGHT -> AppIcons.ThemeLight
                                                ThemeMode.DARK -> AppIcons.ThemeDark
                                            }
                                            DueBookFilterPill(
                                                label = mode.label,
                                                selected = profile.themeMode == mode,
                                                leadingIcon = modeIcon,
                                                onClick = { viewModel.setThemeMode(mode) },
                                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = scheme.outlineVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Sort,
                                            contentDescription = null,
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(DueBookDimens.IconSmall)
                                        )
                                        Text(
                                            text = "Default Account Sort",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SortOrder.entries.forEach { order ->
                                            val sortIcon = when (order) {
                                                SortOrder.HIGHEST_DUE -> AppIcons.TrendingUp
                                                SortOrder.RECENT -> AppIcons.Clock
                                                SortOrder.NAME_ASC -> AppIcons.SortAlpha
                                            }
                                            DueBookFilterPill(
                                                label = order.label,
                                                selected = profile.sortOrder == order,
                                                leadingIcon = sortIcon,
                                                onClick = { viewModel.setSortOrder(order) },
                                                modifier = Modifier.testTag("sort_${order.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Google Drive AppData Auto-Backup & Restore Card
                    item(key = "google_drive_backup_card") {
                        DueBookCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(DueBookDimens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.CloudDone,
                                        contentDescription = null,
                                        tint = if (profile.isGoogleConnected) scheme.primary else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(DueBookDimens.IconLarge)
                                    )
                                    Text(
                                        text = "Google Drive Auto-Backup",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                }

                                if (!profile.isGoogleConnected) {
                                    Text(
                                        text = "Sign in with Google to automatically back up all accounts and entries to your private Drive app folder. Restore anytime on a new phone.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                    DueBookButton(
                                        onClick = { startGoogleConnect(accountEmail = null) },
                                        enabled = !isBusy,
                                        isLoading = isConnecting || isCheckingDrive,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("google_sign_in_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sign_in_with_google),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = profile.googleEmail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface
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
                                        color = when {
                                            backupState is BackupState.NeedsReconnect -> scheme.error
                                            profile.hasPendingBackup || backupState is BackupState.Error -> finance.warning
                                            else -> scheme.onSurfaceVariant
                                        }
                                    )

                                    if (backupState is BackupState.NeedsReconnect) {
                                        DueBookButton(
                                            onClick = { startGoogleConnect(accountEmail = profile.googleEmail) },
                                            enabled = !isBusy,
                                            variant = DueBookButtonVariant.SecondaryGold,
                                            modifier = Modifier
                                                .fillMaxWidth()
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
                                        horizontalArrangement = Arrangement.spacedBy(DueBookDimens.ItemSpacing)
                                    ) {
                                        DueBookButton(
                                            onClick = { viewModel.backupNow() },
                                            enabled = !isBusy,
                                            isLoading = backupState is BackupState.BackingUp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("backup_now_button")
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(DueBookDimens.IconSmall)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Back up now", style = MaterialTheme.typography.labelLarge)
                                        }

                                        DueBookButton(
                                            onClick = { viewModel.checkForRestore() },
                                            enabled = !isBusy,
                                            isLoading = isCheckingDrive || backupState is BackupState.Restoring,
                                            variant = DueBookButtonVariant.Outline,
                                            modifier = Modifier.testTag("restore_backup_button")
                                        ) {
                                            Text("Restore", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }

                                    DueBookButton(
                                        onClick = { viewModel.disconnectGoogle() },
                                        enabled = !isBusy,
                                        variant = DueBookButtonVariant.Outline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.SignOut,
                                            contentDescription = "Disconnect Google Drive",
                                            tint = scheme.error,
                                            modifier = Modifier.size(DueBookDimens.IconSmall)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.sign_out),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // App Version, Manual Updates & Privacy Policy Card
                    item(key = "app_updates_card") {
                        DueBookCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(DueBookDimens.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.app_and_updates),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.check_for_updates_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )

                                DueBookButton(
                                    onClick = { openExternalUrl(RELEASES_URL) },
                                    variant = DueBookButtonVariant.Outline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("check_updates_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(DueBookDimens.IconSmall)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.check_for_updates),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                HorizontalDivider(color = scheme.outlineVariant)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressBounceClickable(scaleDown = 0.98f) {
                                            openExternalUrl(PRIVACY_POLICY_URL)
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("privacy_policy_link"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.privacy_policy),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Icon(
                                        imageVector = AppIcons.CaretRight,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(DueBookDimens.IconSmall)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Frosted Glass Top Bar (Haze)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .dueBookGlass(hazeState = hazeState, showBottomBorder = true)
                    .padding(top = statusBarTop),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = DueBookDimens.ContentMaxWidth)
                        .fillMaxWidth()
                        .height(topBarHeight)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DueBookIconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground,
                            modifier = Modifier.size(DueBookDimens.IconLarge)
                        )
                    }
                    Text(
                        text = stringResource(R.string.profile_and_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground
                    )
                }
            }
        }
    }

    var lastRestoreSummary by remember { mutableStateOf(pendingRestore) }
    LaunchedEffect(pendingRestore) {
        if (pendingRestore != null) {
            lastRestoreSummary = pendingRestore
        }
    }
    val restoreSummary = pendingRestore ?: lastRestoreSummary

    DueBookDialog(
        visible = pendingRestore != null && restoreSummary != null,
        onDismissRequest = { viewModel.dismissRestoreDialog(uploadLocalInstead = false) },
        title = "Drive Backup Found",
        text = restoreSummary?.let { summary ->
            buildString {
                append("Found a backup from ")
                append(Formatters.formatRelativeSync(summary.updatedAtMillis))
                append(" with ${summary.ledgerCount} account(s) and ${summary.entryCount} entry(ies).\n\n")
                append("Restoring will replace current local data on this device.")
            }
        },
        dismissButton = {
            DueBookButton(
                onClick = { viewModel.dismissRestoreDialog(uploadLocalInstead = true) },
                variant = DueBookButtonVariant.Ghost
            ) {
                Text("Keep Local")
            }
        },
        confirmButton = {
            DueBookButton(
                onClick = {
                    restoreSummary?.let { viewModel.confirmRestore(it.rawJson) }
                },
                modifier = Modifier.testTag("confirm_restore_button")
            ) {
                Text("Restore Backup")
            }
        }
    )
}
