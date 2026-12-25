package com.duebook.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.duebook.app.ui.components.DueBookSnackbarHost
import com.duebook.app.ui.components.LedgerEditorSheet
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.ui.theme.MoneyCardStyle
import com.duebook.app.ui.theme.MoneyExprStyle
import com.duebook.app.ui.viewmodel.LedgerDetailViewModel
import com.duebook.app.util.Formatters
import com.duebook.app.util.Money
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDetailScreen(
    viewModel: LedgerDetailViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val finance = LocalFinanceColors.current

    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val entriesState by viewModel.entriesState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showMenu by remember { mutableStateOf(false) }
    var showEditLedgerSheet by remember { mutableStateOf(false) }
    var showDeleteLedgerDialog by remember { mutableStateOf(false) }
    var activeEntryType by remember { mutableStateOf<EntryType?>(null) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    LaunchedEffect(snackbarEvent?.id) {
        val current = snackbarEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = current.message,
            actionLabel = current.actionLabel,
            duration = if (current.isUndoDelete) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && current.isUndoDelete) {
            viewModel.undoDeleteEntry()
        }
        viewModel.clearSnackbarEvent()
    }

    val currentLedger = (ledgerState as? UiState.Success)?.data
    val allEntries = (entriesState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { DueBookSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                expandedHeight = 52.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = currentLedger?.name ?: "Account",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        currentLedger?.let {
                            Text(
                                text = it.category.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (currentLedger != null) {
                        IconButton(
                            onClick = {
                                val text = Formatters.buildShareSummary(currentLedger, allEntries)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share summary"))
                                } catch (_: Exception) {
                                    // No app available to handle share intent
                                }
                            },
                            modifier = Modifier.testTag("share_summary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share_summary)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.testTag("ledger_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More options"
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.edit_account)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        showMenu = false
                                        showEditLedgerSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.delete_account),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            AppIcons.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDeleteLedgerDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (currentLedger != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { activeEntryType = EntryType.DUE },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = finance.dueActionBg,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("add_due_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.add_due),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { activeEntryType = EntryType.PAYMENT },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = finance.paidActionBg,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("record_payment_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = ledgerState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Account not found",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                TextButton(onClick = onBack) { Text("Back to Accounts") }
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

                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 4.dp,
                                bottom = 18.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EntryFilter.entries.forEach { filter ->
                                        val count = when (filter) {
                                            EntryFilter.ALL -> allEntries.size
                                            EntryFilter.DUE -> allEntries.count { it.type == EntryType.DUE }
                                            EntryFilter.PAYMENT -> allEntries.count { it.type == EntryType.PAYMENT }
                                        }
                                        val filterIcon = when (filter) {
                                            EntryFilter.ALL -> AppIcons.ViewList
                                            EntryFilter.DUE -> AppIcons.AddCircleOutline
                                            EntryFilter.PAYMENT -> AppIcons.CheckCircleOutline
                                        }
                                        FilterChip(
                                            selected = selectedFilter == filter,
                                            onClick = { viewModel.onFilterSelected(filter) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = filterIcon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            label = { Text("${filter.label} ($count)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.height(36.dp)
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
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }

                                is UiState.Success -> {
                                    if (filteredEntries.isEmpty()) {
                                        item(key = "empty_entries") {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(24.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (allEntries.isEmpty()) {
                                                            stringResource(R.string.empty_entries_title)
                                                        } else {
                                                            "No matching entries"
                                                        },
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = if (allEntries.isEmpty()) {
                                                            stringResource(R.string.empty_entries_body)
                                                        } else {
                                                            "Switch the filter above to see all records."
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    if (allEntries.isNotEmpty() && selectedFilter != EntryFilter.ALL) {
                                                        TextButton(
                                                            onClick = { viewModel.onFilterSelected(EntryFilter.ALL) },
                                                            modifier = Modifier
                                                                .height(36.dp)
                                                                .testTag("show_all_entries_button")
                                                        ) {
                                                            Text("Show All")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        groupedByDate.forEach { (dateLabel, entriesForDay) ->
                                            item(key = "date_$dateLabel") {
                                                Text(
                                                    text = dateLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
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

    if (showDeleteLedgerDialog && currentLedger != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showDeleteLedgerDialog = false },
            title = { Text("Delete \"${currentLedger.name}\"?") },
            text = { Text("All entries inside this account will be permanently removed from your ledger.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteLedger(
                            onDeleted = {
                                showDeleteLedgerDialog = false
                                onBack()
                            }
                        )
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteLedgerDialog = false },
                    enabled = !isSaving
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountBreakdownCard(
    ledger: Ledger,
    onPhoneCopied: () -> Unit
) {
    val context = LocalContext.current
    val finance = LocalFinanceColors.current
    val balancePaisa = ledger.currentBalancePaisa
    val status = ledger.balanceStatus
    val balanceColor = when (status) {
        BalanceStatus.DUE -> finance.dueText
        BalanceStatus.ADVANCE -> finance.paidText
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.onSurface
    }
    val balanceContainer = when (status) {
        BalanceStatus.DUE -> finance.dueContainer
        BalanceStatus.ADVANCE -> finance.paidContainer
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Current balance highlight strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = balanceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            color = balanceColor
                        )
                        Text(
                            text = "Previous + Added − Paid",
                            style = MaterialTheme.typography.labelSmall,
                            color = balanceColor.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = Money.formatAmount(abs(balancePaisa)),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = balanceColor
                    )
                }
            }

            // Three exact SQL-aggregated calculation columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreakdownStatColumn(
                    label = stringResource(R.string.opening_due),
                    value = Money.formatAmount(ledger.openingDuePaisa),
                    valueColor = MaterialTheme.colorScheme.onSurface,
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!ledger.phone.isNullOrBlank()) {
                        val phoneNumber = ledger.phone
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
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
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = "Call or long-press to copy phone number",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = phoneNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (!ledger.address.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Address",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = ledger.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!ledger.note.isNullOrBlank()) {
                        Text(
                            text = ledger.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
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
}

@Composable
private fun EntryRowCard(
    entry: LedgerEntry,
    runningBalancePaisa: Long?,
    onClick: () -> Unit
) {
    val finance = LocalFinanceColors.current
    val isDue = entry.type == EntryType.DUE
    val accent = if (isDue) finance.dueText else finance.paidText
    val container = if (isDue) finance.dueContainer else finance.paidContainer
    val timeLabel = remember(entry.entryDateMillis) { Formatters.formatTime(entry.entryDateMillis) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("entry_row_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDue) AppIcons.ArrowUpward else AppIcons.ArrowDownward,
                    contentDescription = if (isDue) "Due expense" else "Payment recorded",
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = entry.note?.takeIf { it.isNotBlank() }
                        ?: if (isDue) "Credit expense" else "Payment received",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry.expression.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Calculate,
                            contentDescription = "Calculation expression",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (timeLabel.isNotEmpty()) "${entry.expression} • $timeLabel" else entry.expression,
                            style = MoneyExprStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isDue) "+" else "−") + Money.formatAmount(entry.amountPaisa),
                    style = MoneyCardStyle,
                    color = accent,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
