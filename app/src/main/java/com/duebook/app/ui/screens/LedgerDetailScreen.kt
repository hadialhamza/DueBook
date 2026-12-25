package com.duebook.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.SnackbarHostState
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
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showMenu by remember { mutableStateOf(false) }
    var showEditLedgerSheet by remember { mutableStateOf(false) }
    var showDeleteLedgerDialog by remember { mutableStateOf(false) }
    var activeEntryType by remember { mutableStateOf<EntryType?>(null) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current)
        viewModel.clearMessage()
    }

    val currentLedger = (ledgerState as? UiState.Success)?.data
    val allEntries = (entriesState as? UiState.Success)?.data.orEmpty()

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
                                text = it.categoryEnum.label,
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
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { activeEntryType = EntryType.DUE },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = finance.dueActionBg,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_due_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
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

                            Button(
                                onClick = { activeEntryType = EntryType.PAYMENT },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = finance.paidActionBg,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("record_payment_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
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
                        val filteredEntries = remember(allEntries, selectedFilter) {
                            when (selectedFilter) {
                                EntryFilter.ALL -> allEntries
                                EntryFilter.DUE -> allEntries.filter { it.entryTypeEnum == EntryType.DUE }
                                EntryFilter.PAYMENT -> allEntries.filter { it.entryTypeEnum == EntryType.PAYMENT }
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
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "breakdown_card") {
                                AccountBreakdownCard(ledger = ledger)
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
                                            EntryFilter.DUE -> allEntries.count { it.entryTypeEnum == EntryType.DUE }
                                            EntryFilter.PAYMENT -> allEntries.count { it.entryTypeEnum == EntryType.PAYMENT }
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
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text("${filter.label} ($count)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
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
            currentDueBalance = currentLedger.currentBalance,
            initialType = activeEntryType!!,
            isSaving = isSaving,
            onDismiss = { activeEntryType = null },
            onSave = { type, amount, expression, note, dateMillis ->
                viewModel.addEntry(
                    type = type,
                    amount = amount,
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
            currentDueBalance = currentLedger.currentBalance,
            initialType = target.entryTypeEnum,
            editingEntry = target,
            isSaving = isSaving,
            onDismiss = { editingEntry = null },
            onSave = { type, amount, expression, note, dateMillis ->
                viewModel.updateEntry(
                    entryId = target.id,
                    newType = type,
                    newAmount = amount,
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
            onSave = { name, category, openingDue, phone, address, note ->
                viewModel.updateLedger(
                    name = name,
                    category = category,
                    openingDue = openingDue,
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

@Composable
private fun AccountBreakdownCard(ledger: Ledger) {
    val finance = LocalFinanceColors.current
    val balance = ledger.currentBalance
    val hasDue = balance > 0.004
    val isAdvance = balance < -0.004
    val balanceColor = when {
        hasDue -> finance.dueText
        isAdvance -> finance.paidText
        else -> MaterialTheme.colorScheme.onSurface
    }
    val balanceContainer = when {
        hasDue -> finance.dueContainer
        isAdvance -> finance.paidContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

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
            // Current balance highlight strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = balanceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when {
                                hasDue -> "Current Due"
                                isAdvance -> "Advance Paid"
                                else -> "All Paid"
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
                        text = Formatters.formatAmount(abs(balance)),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = balanceColor
                    )
                }
            }

            // Three automatic calculation columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreakdownStatColumn(
                    label = stringResource(R.string.opening_due),
                    value = Formatters.formatAmount(ledger.openingDue),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                BreakdownStatColumn(
                    label = stringResource(R.string.total_due_added),
                    value = Formatters.formatAmount(ledger.totalDueAdded),
                    valueColor = finance.dueText,
                    modifier = Modifier.weight(1f)
                )
                BreakdownStatColumn(
                    label = stringResource(R.string.total_paid),
                    value = Formatters.formatAmount(ledger.totalPaid),
                    valueColor = finance.paidText,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!ledger.phone.isNullOrBlank() || !ledger.address.isNullOrBlank() || !ledger.note.isNullOrBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!ledger.phone.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = "Phone number",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = ledger.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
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
}

@Composable
private fun EntryRowCard(
    entry: LedgerEntry,
    onClick: () -> Unit
) {
    val finance = LocalFinanceColors.current
    val isDue = entry.entryTypeEnum == EntryType.DUE
    val accent = if (isDue) finance.dueText else finance.paidText
    val container = if (isDue) finance.dueContainer else finance.paidContainer

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("entry_row_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDue) AppIcons.ArrowUpward else AppIcons.ArrowDownward,
                    contentDescription = if (isDue) "Due expense" else "Payment recorded",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = entry.expression,
                            style = MoneyExprStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = if (isDue) "Added to due" else "Paid & deducted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = (if (isDue) "+" else "−") + Formatters.formatAmount(entry.amount),
                style = MoneyCardStyle,
                color = accent,
                maxLines = 1
            )
        }
    }
}
