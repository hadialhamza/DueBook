package com.duebook.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duebook.app.R
import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.EntryFilter
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerEntry
import com.duebook.app.model.UiState
import com.duebook.app.ui.components.AppIcons
import com.duebook.app.ui.components.CalculatorAmountSheet
import com.duebook.app.ui.components.DueBookButton
import com.duebook.app.ui.components.DueBookButtonVariant
import com.duebook.app.ui.components.DueBookCard
import com.duebook.app.ui.components.DueBookDialog
import com.duebook.app.ui.components.DueBookFilterPill
import com.duebook.app.ui.components.DueBookIconButton
import com.duebook.app.ui.components.DueBookMenuItem
import com.duebook.app.ui.components.DueBookPopoverMenu
import com.duebook.app.ui.components.DueBookWatermarkEmptyState
import com.duebook.app.ui.components.NotificationTone
import com.duebook.app.ui.components.LedgerEditorSheet
import com.duebook.app.ui.components.dueBookGlass
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.ui.theme.MoneyCardStyle
import com.duebook.app.ui.theme.MoneyExprStyle
import com.duebook.app.ui.viewmodel.LedgerDetailViewModel
import com.duebook.app.util.Formatters
import com.duebook.app.util.Money
import com.duebook.app.util.ShareImageGenerator
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun LedgerDetailScreen(
    viewModel: LedgerDetailViewModel,
    sharedByName: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val finance = LocalFinanceColors.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val entriesState by viewModel.entriesState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val hazeState = rememberHazeState()
    var showMenu by remember { mutableStateOf(false) }
    var showEditLedgerSheet by remember { mutableStateOf(false) }
    var showDeleteLedgerDialog by remember { mutableStateOf(false) }
    var activeEntryType by remember { mutableStateOf<EntryType?>(null) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var isSharing by remember { mutableStateOf(false) }

    val currentLedger = (ledgerState as? UiState.Success)?.data
    val allEntries = (entriesState as? UiState.Success)?.data.orEmpty()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBarHeight = 56.dp
    val bottomBarHeight = 64.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        when (val state = ledgerState) {
                is UiState.Loading -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = statusBarTop + topBarHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = scheme.primary)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusBarTop + topBarHeight, start = 24.dp, end = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is UiState.Success -> {
                    val ledger = state.data
                    if (ledger == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = statusBarTop + topBarHeight, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Account not found",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = scheme.onBackground
                                )
                                DueBookButton(
                                    onClick = onBack,
                                    variant = DueBookButtonVariant.Outline
                                ) {
                                    Text("Back to Accounts")
                                }
                            }
                        }
                    } else {
                        val runningBalances = remember(ledger.openingDuePaisa, allEntries) {
                            ledger.computeRunningBalances(allEntries)
                        }
                        val filteredEntries = remember(allEntries, selectedFilter) {
                            when (selectedFilter) {
                                EntryFilter.ALL -> allEntries
                                EntryFilter.DUE -> allEntries.filter { it.type == EntryType.DUE }
                                EntryFilter.PAYMENT -> allEntries.filter { it.type == EntryType.PAYMENT }
                            }
                        }
                        val groupedByDate = remember(filteredEntries) {
                            filteredEntries.groupBy { Formatters.formatDateLabel(it.entryDateMillis) }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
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
                                    top = statusBarTop + topBarHeight + 10.dp,
                                    bottom = bottomBarHeight + navBarBottom + 28.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(DueBookDimens.ItemSpacing)
                            ) {
                                item(key = "breakdown_card") {
                                    AccountBreakdownCard(
                                        ledger = ledger,
                                        onPhoneCopied = { viewModel.showMessage("Phone number copied") }
                                    )
                                }

                                item(key = "entry_filters") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        EntryFilter.entries.forEach { filter ->
                                            val count = when (filter) {
                                                EntryFilter.ALL -> allEntries.size
                                                EntryFilter.DUE -> allEntries.count { it.type == EntryType.DUE }
                                                EntryFilter.PAYMENT -> allEntries.count { it.type == EntryType.PAYMENT }
                                            }
                                            val filterIcon = when (filter) {
                                                EntryFilter.ALL -> AppIcons.ViewList
                                                EntryFilter.DUE -> AppIcons.AddCircle
                                                EntryFilter.PAYMENT -> AppIcons.CheckCircle
                                            }
                                            DueBookFilterPill(
                                                label = "${filter.label} ($count)",
                                                selected = selectedFilter == filter,
                                                leadingIcon = filterIcon,
                                                onClick = { viewModel.onFilterSelected(filter) }
                                            )
                                        }
                                    }
                                }

                                when (entriesState) {
                                    is UiState.Loading -> {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 32.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = scheme.primary,
                                                    modifier = Modifier.size(28.dp),
                                                    strokeWidth = 2.5.dp
                                                )
                                            }
                                        }
                                    }

                                    is UiState.Error -> {
                                        item {
                                            Text(
                                                text = (entriesState as UiState.Error).message,
                                                color = scheme.error,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    }

                                    is UiState.Success -> {
                                        if (filteredEntries.isEmpty()) {
                                            item(key = "empty_entries") {
                                                DueBookCard(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 6.dp)
                                                ) {
                                                    DueBookWatermarkEmptyState(
                                                        icon = if (allEntries.isEmpty()) AppIcons.EmptyEntries else AppIcons.EmptySearch,
                                                        title = if (allEntries.isEmpty()) {
                                                            stringResource(R.string.empty_entries_title)
                                                        } else {
                                                            "No matching entries"
                                                        },
                                                        body = if (allEntries.isEmpty()) {
                                                            stringResource(R.string.empty_entries_body)
                                                        } else {
                                                            "Switch the filter above to see all records."
                                                        },
                                                        action = if (allEntries.isNotEmpty() && selectedFilter != EntryFilter.ALL) {
                                                            {
                                                                DueBookButton(
                                                                    onClick = { viewModel.onFilterSelected(EntryFilter.ALL) },
                                                                    variant = DueBookButtonVariant.Outline,
                                                                    height = DueBookDimens.ChipHeight,
                                                                    modifier = Modifier.testTag("show_all_entries_button")
                                                                ) {
                                                                    Text("Show All", style = MaterialTheme.typography.labelLarge)
                                                                }
                                                            }
                                                        } else null
                                                    )
                                                }
                                            }
                                        } else {
                                            groupedByDate.forEach { (dateLabel, entriesForDay) ->
                                                item(key = "date_$dateLabel") {
                                                    Text(
                                                        text = dateLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = scheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                                                    )
                                                }
                                                items(
                                                    items = entriesForDay,
                                                    key = { it.id }
                                                ) { entry ->
                                                    EntryRowCard(
                                                        entry = entry,
                                                        runningBalancePaisa = runningBalances[entry.id],
                                                        onClick = { editingEntry = entry }
                                                    )
                                                }
                                            }
                                        }
                                    }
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
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground,
                            modifier = Modifier.size(DueBookDimens.IconLarge)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentLedger?.name ?: "Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        currentLedger?.let {
                            Text(
                                text = it.category.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    if (currentLedger != null) {
                        DueBookIconButton(
                            enabled = !isSharing,
                            onClick = {
                                if (isSharing) return@DueBookIconButton
                                isSharing = true
                                scope.launch {
                                    val result = ShareImageGenerator.generateAndGetUri(
                                        context = context,
                                        ledger = currentLedger,
                                        entries = allEntries,
                                        sharedByName = sharedByName
                                    )
                                    isSharing = false
                                    result.fold(
                                        onSuccess = { imageUri ->
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, imageUri)
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "DueBook Statement — ${currentLedger.name}"
                                                )
                                                clipData = ClipData.newRawUri("DueBook Statement", imageUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            try {
                                                context.startActivity(
                                                    Intent.createChooser(sendIntent, "Share statement")
                                                )
                                            } catch (_: Exception) {
                                                viewModel.showMessage(
                                                    "No app available to share image.",
                                                    NotificationTone.Warning
                                                )
                                            }
                                        },
                                        onFailure = {
                                            viewModel.showMessage(
                                                "Could not generate share image.",
                                                NotificationTone.Error
                                            )
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("share_summary_button")
                        ) {
                            if (isSharing) {
                                CircularProgressIndicator(
                                    color = scheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(DueBookDimens.IconMedium)
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.Share,
                                    contentDescription = stringResource(R.string.share_summary),
                                    tint = scheme.onBackground,
                                    modifier = Modifier.size(DueBookDimens.IconLarge)
                                )
                            }
                        }

                        DueBookPopoverMenu(
                            expanded = showMenu,
                            onExpandedChange = { showMenu = it },
                            anchor = {
                                DueBookIconButton(
                                    onClick = { showMenu = !showMenu },
                                    modifier = Modifier.testTag("ledger_menu_button")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.MoreVert,
                                        contentDescription = "More options",
                                        tint = scheme.onBackground,
                                        modifier = Modifier.size(DueBookDimens.IconLarge)
                                    )
                                }
                            }
                        ) {
                            DueBookMenuItem(
                                label = stringResource(R.string.edit_account),
                                icon = AppIcons.Edit,
                                onClick = {
                                    showMenu = false
                                    showEditLedgerSheet = true
                                }
                            )
                            DueBookMenuItem(
                                label = stringResource(R.string.delete_account),
                                icon = AppIcons.Delete,
                                tint = scheme.error,
                                onClick = {
                                    showMenu = false
                                    showDeleteLedgerDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Frosted Glass Bottom Action Bar (Haze)
            if (currentLedger != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .dueBookGlass(hazeState = hazeState, showTopBorder = true)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = DueBookDimens.ContentMaxWidth)
                            .fillMaxWidth()
                            .padding(horizontal = DueBookDimens.ScreenPadding, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DueBookButton(
                            onClick = { activeEntryType = EntryType.DUE },
                            variant = DueBookButtonVariant.Due,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_due_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.Add,
                                contentDescription = null,
                                modifier = Modifier.size(DueBookDimens.IconSmall)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.add_due),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        DueBookButton(
                            onClick = { activeEntryType = EntryType.PAYMENT },
                            variant = DueBookButtonVariant.Paid,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("record_payment_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(DueBookDimens.IconSmall)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.record_payment),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

    if (currentLedger != null && activeEntryType != null) {
        CalculatorAmountSheet(
            ledger = currentLedger,
            initialType = activeEntryType!!,
            isSaving = isSaving,
            onDismiss = { activeEntryType = null },
            onSave = { type, amountPaisa, expression, note, dateMillis ->
                viewModel.addEntry(
                    type = type,
                    amountPaisa = amountPaisa,
                    expression = expression,
                    note = note,
                    entryDateMillis = dateMillis,
                    onComplete = { activeEntryType = null }
                )
            }
        )
    }

    if (currentLedger != null && editingEntry != null) {
        val target = editingEntry!!
        CalculatorAmountSheet(
            ledger = currentLedger,
            initialType = target.type,
            editingEntry = target,
            isSaving = isSaving,
            onDismiss = { editingEntry = null },
            onSave = { type, amountPaisa, expression, note, dateMillis ->
                viewModel.updateEntry(
                    entryId = target.id,
                    newType = type,
                    newAmountPaisa = amountPaisa,
                    newExpression = expression,
                    newNote = note,
                    newDateMillis = dateMillis,
                    onComplete = { editingEntry = null }
                )
            },
            onDelete = {
                viewModel.deleteEntry(
                    entryId = target.id,
                    onComplete = { editingEntry = null }
                )
            }
        )
    }

    if (currentLedger != null && showEditLedgerSheet) {
        LedgerEditorSheet(
            editingLedger = currentLedger,
            isSaving = isSaving,
            onDismiss = { showEditLedgerSheet = false },
            onSave = { name, category, openingDuePaisa, phone, address, note ->
                viewModel.updateLedger(
                    name = name,
                    category = category,
                    openingDuePaisa = openingDuePaisa,
                    phone = phone,
                    address = address,
                    note = note,
                    onComplete = { showEditLedgerSheet = false }
                )
            }
        )
    }

    var lastDeleteLedgerName by remember { mutableStateOf(currentLedger?.name.orEmpty()) }
    androidx.compose.runtime.LaunchedEffect(currentLedger?.name) {
        if (currentLedger != null) {
            lastDeleteLedgerName = currentLedger.name
        }
    }

    DueBookDialog(
        visible = showDeleteLedgerDialog && currentLedger != null,
        onDismissRequest = { if (!isSaving) showDeleteLedgerDialog = false },
        title = "Delete \"$lastDeleteLedgerName\"?",
        text = "All entries inside this account will be permanently removed from your ledger.",
        dismissButton = {
            DueBookButton(
                onClick = { showDeleteLedgerDialog = false },
                variant = DueBookButtonVariant.Ghost,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
        confirmButton = {
            DueBookButton(
                onClick = {
                    viewModel.deleteLedger(
                        onDeleted = {
                            showDeleteLedgerDialog = false
                            onBack()
                        }
                    )
                },
                variant = DueBookButtonVariant.Destructive,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.delete))
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountBreakdownCard(
    ledger: Ledger,
    onPhoneCopied: () -> Unit
) {
    val context = LocalContext.current
    val finance = LocalFinanceColors.current
    val scheme = MaterialTheme.colorScheme
    val balancePaisa = ledger.currentBalancePaisa
    val status = ledger.balanceStatus
    val onContainerColor = when (status) {
        BalanceStatus.DUE -> finance.onDueContainer
        BalanceStatus.ADVANCE -> finance.onPaidContainer
        BalanceStatus.SETTLED -> scheme.onSurface
    }
    val balanceContainer = when (status) {
        BalanceStatus.DUE -> finance.dueContainer
        BalanceStatus.ADVANCE -> finance.paidContainer
        BalanceStatus.SETTLED -> scheme.surfaceVariant
    }

    DueBookCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DueBookDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Current balance highlight strip (uses onDueContainer/onPaidContainer for AA contrast!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DueBookDimens.RadiusControl))
                    .background(balanceContainer)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (status) {
                            BalanceStatus.DUE -> "Current Due"
                            BalanceStatus.ADVANCE -> "Advance Paid"
                            BalanceStatus.SETTLED -> "All Paid"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = onContainerColor
                    )
                    Text(
                        text = "Previous + Added − Paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = onContainerColor.copy(alpha = 0.85f)
                    )
                }
                AnimatedContent(
                    targetState = Money.formatAmount(abs(balancePaisa)),
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "detail_balance_anim"
                ) { formatted ->
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = onContainerColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DueBookDimens.ItemSpacing)
            ) {
                BreakdownStatColumn(
                    label = stringResource(R.string.opening_due),
                    value = Money.formatAmount(ledger.openingDuePaisa),
                    valueColor = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BreakdownStatColumn(
                    label = stringResource(R.string.total_due_added),
                    value = Money.formatAmount(ledger.totalDueAddedPaisa),
                    valueColor = finance.dueText,
                    modifier = Modifier.weight(1f)
                )
                BreakdownStatColumn(
                    label = stringResource(R.string.total_paid),
                    value = Money.formatAmount(ledger.totalPaidPaisa),
                    valueColor = finance.paidText,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!ledger.phone.isNullOrBlank() || !ledger.address.isNullOrBlank() || !ledger.note.isNullOrBlank()) {
                HorizontalDivider(color = scheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (!ledger.phone.isNullOrBlank()) {
                        val phoneNumber = ledger.phone
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                                .combinedClickable(
                                    onClick = {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(phoneNumber)}".toUri())
                                        try {
                                            context.startActivity(dialIntent)
                                        } catch (_: Exception) {
                                            // No dialer available
                                        }
                                    },
                                    onLongClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Phone", phoneNumber))
                                        onPhoneCopied()
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 3.dp)
                                .testTag("ledger_phone_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Phone,
                                contentDescription = "Call or long-press to copy phone number",
                                tint = scheme.primary,
                                modifier = Modifier.size(DueBookDimens.IconSmall)
                            )
                            Text(
                                text = phoneNumber,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = scheme.primary
                            )
                        }
                    }
                    if (!ledger.address.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Location,
                                contentDescription = "Address",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(DueBookDimens.IconSmall)
                            )
                            Text(
                                text = ledger.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!ledger.note.isNullOrBlank()) {
                        Text(
                            text = ledger.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EntryRowCard(
    entry: LedgerEntry,
    runningBalancePaisa: Long?,
    onClick: () -> Unit
) {
    val finance = LocalFinanceColors.current
    val scheme = MaterialTheme.colorScheme
    val isDue = entry.type == EntryType.DUE
    val amountColor = if (isDue) finance.dueText else finance.paidText
    val onContainer = if (isDue) finance.onDueContainer else finance.onPaidContainer
    val container = if (isDue) finance.dueContainer else finance.paidContainer
    val timeLabel = remember(entry.entryDateMillis) { Formatters.formatTime(entry.entryDateMillis) }

    DueBookCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entry_row_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDue) AppIcons.ArrowDue else AppIcons.ArrowPaid,
                    contentDescription = if (isDue) "Due expense" else "Payment recorded",
                    tint = onContainer,
                    modifier = Modifier.size(DueBookDimens.IconMedium)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.note?.takeIf { it.isNotBlank() }
                        ?: if (isDue) "Credit expense" else "Payment received",
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry.expression.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Calculator,
                            contentDescription = "Calculation expression",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(DueBookDimens.IconSmall)
                        )
                        Text(
                            text = if (timeLabel.isNotEmpty()) "${entry.expression} • $timeLabel" else entry.expression,
                            style = MoneyExprStyle,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val subtitle = buildString {
                        append(if (isDue) "Added to due" else "Paid & deducted")
                        if (timeLabel.isNotEmpty()) {
                            append(" • ")
                            append(timeLabel)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = (if (isDue) "+" else "−") + Money.formatAmount(entry.amountPaisa),
                    style = MoneyCardStyle,
                    color = amountColor,
                    maxLines = 1
                )
                if (runningBalancePaisa != null) {
                    val balLabel = when {
                        runningBalancePaisa > 0L -> "Bal: ${Money.formatAmount(runningBalancePaisa)}"
                        runningBalancePaisa < 0L -> "Adv: ${Money.formatAmount(abs(runningBalancePaisa))}"
                        else -> "Settled"
                    }
                    Text(
                        text = balLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
