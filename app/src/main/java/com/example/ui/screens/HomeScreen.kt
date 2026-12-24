package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Ledger
import com.example.model.LedgerFilter
import com.example.model.SortOrder
import com.example.model.UiState
import com.example.ui.components.DueBookSnackbarHost
import com.example.ui.components.LedgerEditorSheet
import com.example.ui.components.ProfileAvatar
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
    googleDisplayName: String,
    googleEmail: String,
    googlePhotoUrl: String?,
    onOpenLedger: (String) -> Unit,
    onOpenProfile: () -> Unit
) {
    val ledgersState by viewModel.ledgersState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSearchExpanded by viewModel.isSearchExpanded.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current)
        viewModel.clearMessage()
    }

    val effectiveDisplayName = profile.displayName.ifBlank { googleDisplayName }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { DueBookSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("new_account_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.new_account),
                    modifier = Modifier.size(26.dp)
                )
            }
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
                // Header bar with logo icon + app name + short description + profile avatar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_duebook_logo),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.dashboard_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_button")
                    ) {
                        ProfileAvatar(
                            customAvatarPath = profile.customAvatarPath,
                            googlePhotoUrl = googlePhotoUrl,
                            displayName = effectiveDisplayName,
                            fallbackEmail = googleEmail,
                            modifier = Modifier.fillMaxSize()
                        )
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
                        val filteredAndSorted = remember(allLedgers, searchQuery, selectedFilter, profile.sortOrder) {
                            val q = searchQuery.trim().lowercase()
                            val filtered = allLedgers.filter { ledger ->
                                val matchesQuery = q.isEmpty() ||
                                    ledger.name.lowercase().contains(q) ||
                                    ledger.categoryEnum.label.lowercase().contains(q) ||
                                    (ledger.address?.lowercase()?.contains(q) == true) ||
                                    (ledger.note?.lowercase()?.contains(q) == true)
                                val matchesFilter = when (selectedFilter) {
                                    LedgerFilter.ALL -> true
                                    LedgerFilter.HAS_DUE -> ledger.currentBalance > 0.004
                                    LedgerFilter.SETTLED -> ledger.currentBalance <= 0.004
                                }
                                matchesQuery && matchesFilter
                            }
                            when (profile.sortOrder) {
                                SortOrder.HIGHEST_DUE -> filtered.sortedWith(
                                    compareByDescending<Ledger> { it.currentBalance }.thenByDescending { it.updatedAtMillis }
                                )
                                SortOrder.RECENT -> filtered.sortedByDescending { it.updatedAtMillis }
                                SortOrder.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 92.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (profile.compactCards) 8.dp else 12.dp)
                        ) {
                            item(key = "hero_summary") {
                                TotalDueHeroCard(ledgers = allLedgers)
                            }

                            if (allLedgers.isNotEmpty()) {
                                item(key = "filter_and_search") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LedgerFilter.entries.forEach { filter ->
                                                    val count = when (filter) {
                                                        LedgerFilter.ALL -> allLedgers.size
                                                        LedgerFilter.HAS_DUE -> allLedgers.count { it.currentBalance > 0.004 }
                                                        LedgerFilter.SETTLED -> allLedgers.count { it.currentBalance <= 0.004 }
                                                    }
                                                    val filterIcon = when (filter) {
                                                        LedgerFilter.ALL -> Icons.Rounded.ViewList
                                                        LedgerFilter.HAS_DUE -> Icons.Rounded.Schedule
                                                        LedgerFilter.SETTLED -> Icons.Rounded.CheckCircleOutline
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
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("filter_${filter.name.lowercase()}")
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSearchExpanded) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSearchExpanded) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                    } else {
                                                        MaterialTheme.colorScheme.outline
                                                    }
                                                )
                                            ) {
                                                IconButton(
                                                    onClick = viewModel::toggleSearchExpanded,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("search_toggle_button")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                                        contentDescription = if (isSearchExpanded) "Close search" else "Search accounts",
                                                        tint = if (isSearchExpanded) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(visible = isSearchExpanded) {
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
                                                shape = RoundedCornerShape(14.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("search_accounts_input")
                                            )
                                        }
                                    }
                                }
                            }

                            if (allLedgers.isEmpty()) {
                                item(key = "empty_all") {
                                    EmptyLedgersState()
                                }
                            } else if (filteredAndSorted.isEmpty()) {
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
                                        text = "Accounts (${filteredAndSorted.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                items(
                                    items = filteredAndSorted,
                                    key = { it.id }
                                ) { ledger ->
                                    LedgerCard(
                                        ledger = ledger,
                                        compact = profile.compactCards,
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
            isSaving = isSaving,
            onDismiss = { showCreateSheet = false },
            onSave = { name, category, openingDue, phone, address, note ->
                viewModel.createLedger(
                    name = name,
                    category = category,
                    openingDue = openingDue,
                    phone = phone,
                    address = address,
                    note = note,
                    onCreated = { createdId ->
                        showCreateSheet = false
                        onOpenLedger(createdId)
                    }
                )
            }
        )
    }
}

@Composable
private fun TotalDueHeroCard(ledgers: List<Ledger>) {
    val finance = LocalFinanceColors.current
    val totalDue = remember(ledgers) { ledgers.sumOf { it.currentBalance.coerceAtLeast(0.0) } }
    val totalBilled = remember(ledgers) { ledgers.sumOf { it.openingDue + it.totalDueAdded } }
    val totalPaid = remember(ledgers) { ledgers.sumOf { it.totalPaid } }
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
                    color = Color.White.copy(alpha = 0.88f)
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.18f)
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
                text = Formatters.formatAmount(totalDue),
                style = MoneyHeroStyle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMiniStat(
                    label = "Total Billed",
                    value = Formatters.formatAmount(totalBilled),
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = "Total Paid",
                    value = Formatters.formatAmount(totalPaid),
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
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f)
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
    compact: Boolean,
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
        else -> "Paid"
    }
    val iconBg = when {
        hasDue -> finance.dueContainer
        isAdvance -> finance.paidContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 14.dp else 18.dp))
            .clickable(onClick = onClick)
            .testTag("ledger_card_${ledger.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 40.dp else 46.dp)
                    .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ledger.categoryEnum.icon(),
                    contentDescription = ledger.categoryEnum.label,
                    tint = amountColor,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = ledger.name,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(ledger.categoryEnum.label)
                    if (!ledger.address.isNullOrBlank()) {
                        append("  •  ")
                        append(ledger.address)
                    } else if (ledger.updatedAtMillis > 0L) {
                        append("  •  ")
                        append(Formatters.formatDateLabel(ledger.updatedAtMillis))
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
                    text = Formatters.formatAmount(abs(balance)),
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_duebook_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(260.dp)
                .alpha(0.12f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.empty_ledgers_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.empty_ledgers_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
