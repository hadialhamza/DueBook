package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Ledger
import com.example.model.LedgerFilter
import com.example.model.UiState
import com.example.ui.components.AccountSheet
import com.example.ui.components.LedgerEditorSheet
import com.example.ui.components.icon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.viewmodel.HomeViewModel
import com.example.util.Formatters
import kotlin.math.abs

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    userDisplayName: String,
    userEmail: String,
    onOpenLedger: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val ledgersState by viewModel.ledgersState.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current)
        viewModel.clearMessage()
    }

    val avatarInitial = remember(userDisplayName, userEmail) {
        userDisplayName.firstOrNull()?.uppercaseChar()?.toString()
            ?: userEmail.firstOrNull()?.uppercaseChar()?.toString()
            ?: "U"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create new ledger account"
                    )
                },
                text = { Text(stringResource(R.string.new_account), fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("new_account_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Synced with Google ID",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = { showAccountSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = avatarInitial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                when (val state = ledgersState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Couldn't load your ledgers",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val allLedgers = state.data
                        val filteredLedgers = remember(allLedgers, searchQuery, selectedFilter) {
                            val q = searchQuery.trim().lowercase()
                            allLedgers.filter { ledger ->
                                val matchesQuery = q.isEmpty() ||
                                    ledger.name.lowercase().contains(q) ||
                                    ledger.categoryEnum.label.lowercase().contains(q) ||
                                    (ledger.note?.lowercase()?.contains(q) == true)
                                val matchesFilter = when (selectedFilter) {
                                    LedgerFilter.ALL -> true
                                    LedgerFilter.HAS_DUE -> ledger.currentBalance > 0.004
                                    LedgerFilter.SETTLED -> ledger.currentBalance <= 0.004
                                }
                                matchesQuery && matchesFilter
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "hero_summary") {
                                TotalDueHeroCard(
                                    ledgers = allLedgers,
                                    defaultCurrency = userSettings.defaultCurrency
                                )
                            }

                            if (allLedgers.isNotEmpty()) {
                                item(key = "search_and_filter") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = viewModel::onSearchQueryChanged,
                                            placeholder = { Text(stringResource(R.string.search_hint)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            trailingIcon = {
                                                if (searchQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = { viewModel.onSearchQueryChanged("") }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Clear search"
                                                        )
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("search_accounts_input")
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LedgerFilter.entries.forEach { filter ->
                                                val count = when (filter) {
                                                    LedgerFilter.ALL -> allLedgers.size
                                                    LedgerFilter.HAS_DUE -> allLedgers.count { it.currentBalance > 0.004 }
                                                    LedgerFilter.SETTLED -> allLedgers.count { it.currentBalance <= 0.004 }
                                                }
                                                FilterChip(
                                                    selected = selectedFilter == filter,
                                                    onClick = { viewModel.onFilterSelected(filter) },
                                                    label = { Text("${filter.label} ($count)") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("filter_${filter.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (allLedgers.isEmpty()) {
                                item(key = "empty_all") {
                                    EmptyLedgersState()
                                }
                            } else if (filteredLedgers.isEmpty()) {
                                item(key = "empty_filtered") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "No matching accounts",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Try a different name or switch the filter chip.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "list_label") {
                                    Text(
                                        text = "Accounts (${filteredLedgers.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(
                                    items = filteredLedgers,
                                    key = { it.id }
                                ) { ledger ->
                                    LedgerCard(
                                        ledger = ledger,
                                        onClick = { onOpenLedger(ledger.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        LedgerEditorSheet(
            defaultCurrency = userSettings.defaultCurrency,
            isSaving = isSaving,
            onDismiss = { showCreateSheet = false },
            onSave = { name, category, currency, openingDue, phone, note ->
                viewModel.createLedger(
                    name = name,
                    category = category,
                    currency = currency,
                    openingDue = openingDue,
                    phone = phone,
                    note = note,
                    onCreated = { createdId ->
                        showCreateSheet = false
                        onOpenLedger(createdId)
                    }
                )
            }
        )
    }

    if (showAccountSheet) {
        AccountSheet(
            displayName = userDisplayName,
            email = userEmail,
            defaultCurrency = userSettings.defaultCurrency,
            onCurrencySelected = { viewModel.updateDefaultCurrency(it) },
            onSignOut = {
                showAccountSheet = false
                onSignOut()
            },
            onDismiss = { showAccountSheet = false }
        )
    }
}

@Composable
private fun TotalDueHeroCard(
    ledgers: List<Ledger>,
    defaultCurrency: String
) {
    val finance = LocalFinanceColors.current
    val byCurrency = remember(ledgers, defaultCurrency) {
        val grouped = ledgers.groupBy { it.currency }
        if (grouped.isEmpty()) mapOf(defaultCurrency to Triple(0.0, 0.0, 0.0))
        else grouped.mapValues { (_, list) ->
            val outstanding = list.sumOf { it.currentBalance.coerceAtLeast(0.0) }
            val billed = list.sumOf { it.openingDue + it.totalDueAdded }
            val paid = list.sumOf { it.totalPaid }
            Triple(outstanding, billed, paid)
        }
    }
    val primaryCurrency = remember(byCurrency, defaultCurrency) {
        if (defaultCurrency in byCurrency) defaultCurrency else byCurrency.keys.first()
    }
    val (totalDue, totalBilled, totalPaid) = byCurrency[primaryCurrency] ?: Triple(0.0, 0.0, 0.0)
    val accountsWithDue = remember(ledgers) { ledgers.count { it.currentBalance > 0.004 } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(finance.heroStart, finance.heroEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.total_outstanding_due),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$accountsWithDue active",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = Formatters.formatAmount(totalDue, primaryCurrency),
                style = MoneyHeroStyle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (byCurrency.size > 1) {
                val otherSummary = byCurrency
                    .filterKeys { it != primaryCurrency }
                    .entries
                    .joinToString("  •  ") { (sym, stats) ->
                        Formatters.formatAmount(stats.first, sym)
                    }
                Text(
                    text = "Other currencies: $otherSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMiniStat(
                    label = "Total Billed",
                    value = Formatters.formatAmount(totalBilled, primaryCurrency),
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = "Total Paid",
                    value = Formatters.formatAmount(totalPaid, primaryCurrency),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LedgerCard(
    ledger: Ledger,
    onClick: () -> Unit
) {
    val finance = LocalFinanceColors.current
    val balance = ledger.currentBalance
    val hasDue = balance > 0.004
    val isAdvance = balance < -0.004

    val amountColor = when {
        hasDue -> finance.dueText
        isAdvance -> finance.paidText
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        hasDue -> "Due"
        isAdvance -> "Advance"
        else -> "Settled"
    }
    val iconBg = when {
        hasDue -> finance.dueContainer
        isAdvance -> finance.paidContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("ledger_card_${ledger.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ledger.categoryEnum.icon(),
                    contentDescription = ledger.categoryEnum.label,
                    tint = amountColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = ledger.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(ledger.categoryEnum.label)
                    ledger.updatedAt?.let {
                        append("  •  ")
                        append(Formatters.formatDateLabel(it.seconds * 1000L))
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatAmount(abs(balance), ledger.currency),
                    style = MoneyCardStyle,
                    color = amountColor,
                    maxLines = 1
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = amountColor
                )
            }

            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun EmptyLedgersState() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_ledgers)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_ledgers,
            contentDescription = "Empty ledger illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(22.dp))
        )
        Text(
            text = stringResource(R.string.empty_ledgers_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.empty_ledgers_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
