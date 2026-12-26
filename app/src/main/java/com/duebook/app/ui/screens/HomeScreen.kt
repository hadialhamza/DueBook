package com.duebook.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duebook.app.R
import com.duebook.app.model.BackupDotStatus
import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerFilter
import com.duebook.app.model.LedgerSummary
import com.duebook.app.model.SortOrder
import com.duebook.app.model.UiState
import com.duebook.app.ui.components.AppIcons
import com.duebook.app.ui.components.DueBookCard
import com.duebook.app.ui.components.DueBookIconButton
import com.duebook.app.ui.components.DueBookWatermarkEmptyState
import com.duebook.app.ui.components.LedgerEditorSheet
import com.duebook.app.ui.components.ProfileAvatar
import com.duebook.app.ui.components.dueBookGlass
import com.duebook.app.ui.components.icon
import com.duebook.app.ui.components.pressBounceClickable
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.DueBookMotion
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.ui.theme.MoneyCardStyle
import com.duebook.app.ui.theme.MoneyHeroStyle
import com.duebook.app.ui.viewmodel.HomeViewModel
import com.duebook.app.util.Formatters
import com.duebook.app.util.Money
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSearchExpanded by viewModel.isSearchExpanded.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    val hazeState = rememberHazeState()

    val effectiveDisplayName = profile.displayName.ifBlank { googleDisplayName }
    val finance = LocalFinanceColors.current
    val backupDotStatus = remember(profile, backupState) {
        BackupDotStatus.resolve(profile, backupState)
    }
    val backupDotColor = when (backupDotStatus) {
        BackupDotStatus.CONNECTED -> finance.paidText
        BackupDotStatus.PENDING -> finance.warning
        BackupDotStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerHeight = 62.dp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .navigationBarsPadding()
                    .size(DueBookDimens.FabSize)
                    .shadow(10.dp, RoundedCornerShape(DueBookDimens.RadiusCard))
                    .pressBounceClickable(scaleDown = 0.92f) { showCreateSheet = true }
                    .clip(RoundedCornerShape(DueBookDimens.RadiusCard))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(finance.heroStart, finance.heroEnd)
                        )
                    )
                    .border(
                        1.dp,
                        finance.heroAccent.copy(alpha = 0.42f),
                        RoundedCornerShape(DueBookDimens.RadiusCard)
                    )
                    .testTag("new_account_fab")
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.new_account),
                    tint = finance.onHero,
                    modifier = Modifier.size(DueBookDimens.IconLarge)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = ledgersState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusBarTop + headerHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusBarTop + headerHeight, start = 24.dp, end = 24.dp),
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
                                ledger.category.label.lowercase().contains(q) ||
                                (ledger.address?.lowercase()?.contains(q) == true) ||
                                (ledger.note?.lowercase()?.contains(q) == true)
                            val matchesFilter = when (selectedFilter) {
                                LedgerFilter.ALL -> true
                                LedgerFilter.HAS_DUE -> ledger.balanceStatus == BalanceStatus.DUE
                                LedgerFilter.SETTLED -> ledger.balanceStatus != BalanceStatus.DUE
                            }
                            matchesQuery && matchesFilter
                        }
                        when (profile.sortOrder) {
                            SortOrder.HIGHEST_DUE -> filtered.sortedWith(
                                compareByDescending<Ledger> { it.currentBalancePaisa }.thenByDescending { it.updatedAtMillis }
                            )
                            SortOrder.RECENT -> filtered.sortedByDescending { it.updatedAtMillis }
                            SortOrder.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = DueBookDimens.ContentMaxWidth)
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(
                            start = DueBookDimens.ScreenPadding,
                            end = DueBookDimens.ScreenPadding,
                            top = statusBarTop + headerHeight + 10.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(DueBookDimens.ItemSpacing)
                    ) {
                        item(key = "hero_summary") {
                            TotalDueHeroCard(ledgers = allLedgers)
                        }

                        if (allLedgers.isNotEmpty()) {
                            item(key = "filter_and_search") {
                                FilterAndInlineSearchRow(
                                    allLedgers = allLedgers,
                                    selectedFilter = selectedFilter,
                                    searchQuery = searchQuery,
                                    isSearchExpanded = isSearchExpanded,
                                    onFilterSelected = viewModel::onFilterSelected,
                                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                    onSearchExpandedChange = { expanded ->
                                        viewModel.setSearchExpanded(
                                            expanded = expanded,
                                            clearQuery = false
                                        )
                                    },
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        if (allLedgers.isEmpty()) {
                            item(key = "empty_all") {
                                DueBookWatermarkEmptyState(
                                    icon = AppIcons.EmptyLedger,
                                    title = stringResource(R.string.empty_ledgers_title),
                                    body = stringResource(R.string.empty_ledgers_body),
                                    modifier = Modifier.padding(top = 24.dp)
                                )
                            }
                        } else if (filteredAndSorted.isEmpty()) {
                            item(key = "empty_filtered") {
                                DueBookCard(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                    DueBookWatermarkEmptyState(
                                        icon = AppIcons.EmptySearch,
                                        title = "No matching accounts",
                                        body = "Try a different name or switch the filter above."
                                    )
                                }
                            }
                        } else {
                            item(key = "list_label") {
                                Text(
                                    text = "Accounts (${filteredAndSorted.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                                )
                            }
                            items(
                                items = filteredAndSorted,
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

            // Frosted Glass Header Bar (Haze)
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
                        .height(headerHeight)
                        .padding(horizontal = DueBookDimens.ScreenPadding),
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
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                                .border(
                                    1.dp,
                                    finance.heroAccent.copy(alpha = 0.35f),
                                    RoundedCornerShape(DueBookDimens.RadiusSmall)
                                )
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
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

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .pressBounceClickable(scaleDown = 0.92f, onClick = onOpenProfile)
                                .clip(CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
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
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(backupDotColor)
                                .testTag("backup_status_dot")
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        LedgerEditorSheet(
            isSaving = isSaving,
            onDismiss = { showCreateSheet = false },
            onSave = { name, category, openingDuePaisa, phone, address, note ->
                viewModel.createLedger(
                    name = name,
                    category = category,
                    openingDuePaisa = openingDuePaisa,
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
private fun FilterAndInlineSearchRow(
    allLedgers: List<Ledger>,
    selectedFilter: LedgerFilter,
    searchQuery: String,
    isSearchExpanded: Boolean,
    onFilterSelected: (LedgerFilter) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val rowHeight = 42.dp
    val controlShape = RoundedCornerShape(DueBookDimens.RadiusControl)

    val searchFieldState = rememberTextFieldState(initialText = searchQuery)
    val currentSearchQuery by rememberUpdatedState(searchQuery)
    val currentOnSearchQueryChanged by rememberUpdatedState(onSearchQueryChanged)

    LaunchedEffect(searchQuery) {
        if (searchFieldState.text.toString() != searchQuery) {
            searchFieldState.setTextAndPlaceCursorAtEnd(searchQuery)
        }
    }

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { next ->
                if (next != currentSearchQuery) {
                    currentOnSearchQueryChanged(next)
                }
            }
    }

    // Keep the search query displayed during collapse animation and clear it only once closed
    // so the list and trailing clear icon do not jump mid-animation.
    var hadExpandedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            hadExpandedOnce = true
            delay(80L)
            try {
                searchFocusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // Ignore if the field detached during rapid toggle.
            }
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            if (hadExpandedOnce && currentSearchQuery.isNotEmpty()) {
                delay(DueBookMotion.SEARCH_COLLAPSE_MS.toLong())
                currentOnSearchQueryChanged("")
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clipToBounds(),
            contentAlignment = Alignment.CenterEnd
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !isSearchExpanded,
                enter = fadeIn(
                    tween(
                        durationMillis = DueBookMotion.SEARCH_EXPAND_MS,
                        easing = FastOutSlowInEasing
                    )
                ) + slideInHorizontally(
                    initialOffsetX = { -it / 6 },
                    animationSpec = tween(
                        durationMillis = DueBookMotion.SEARCH_EXPAND_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = fadeOut(
                    tween(
                        durationMillis = DueBookMotion.SEARCH_COLLAPSE_MS,
                        easing = FastOutSlowInEasing
                    )
                ) + slideOutHorizontally(
                    targetOffsetX = { -it / 6 },
                    animationSpec = tween(
                        durationMillis = DueBookMotion.SEARCH_COLLAPSE_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(controlShape)
                        .background(scheme.surfaceVariant)
                        .border(1.dp, scheme.outlineVariant, controlShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LedgerFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            LedgerFilter.ALL -> allLedgers.size
                            LedgerFilter.HAS_DUE -> allLedgers.count { it.balanceStatus == BalanceStatus.DUE }
                            LedgerFilter.SETTLED -> allLedgers.count { it.balanceStatus != BalanceStatus.DUE }
                        }
                        val filterIcon = when (filter) {
                            LedgerFilter.ALL -> AppIcons.ViewList
                            LedgerFilter.HAS_DUE -> AppIcons.Clock
                            LedgerFilter.SETTLED -> AppIcons.CheckCircle
                        }
                        SegmentedFilterItem(
                            label = "${filter.label} ($count)",
                            icon = filterIcon,
                            selected = selectedFilter == filter,
                            onClick = { onFilterSelected(filter) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSearchExpanded,
                enter = fadeIn(
                    tween(
                        durationMillis = DueBookMotion.SEARCH_EXPAND_MS,
                        easing = FastOutSlowInEasing
                    )
                ) + expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.SEARCH_EXPAND_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = fadeOut(
                    tween(
                        durationMillis = DueBookMotion.SEARCH_COLLAPSE_MS - 40,
                        easing = FastOutSlowInEasing
                    )
                ) + shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.SEARCH_COLLAPSE_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(controlShape)
                        .background(scheme.surface)
                        .border(1.5.dp, scheme.primary, controlShape)
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(DueBookDimens.IconMedium)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchFieldState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            state = searchFieldState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = scheme.onSurface
                            ),
                            cursorBrush = SolidColor(scheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = KeyboardActionHandler {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("search_accounts_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        DueBookIconButton(
                            onClick = { onSearchQueryChanged("") },
                            size = 26.dp
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "Clear search",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(DueBookDimens.IconSmall)
                            )
                        }
                    }
                }
            }
        }

        DueBookIconButton(
            onClick = { onSearchExpandedChange(!isSearchExpanded) },
            size = rowHeight,
            shape = controlShape,
            containerColor = if (isSearchExpanded) {
                scheme.primaryContainer
            } else {
                scheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (isSearchExpanded) {
                    scheme.primary.copy(alpha = 0.5f)
                } else {
                    scheme.outline
                }
            ),
            modifier = Modifier.testTag("search_toggle_button")
        ) {
            AnimatedContent(
                targetState = isSearchExpanded,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "search_toggle_icon"
            ) { expanded ->
                Icon(
                    imageVector = if (expanded) AppIcons.Close else AppIcons.Search,
                    contentDescription = if (expanded) "Close search" else "Search accounts",
                    tint = if (expanded) {
                        scheme.onPrimaryContainer
                    } else {
                        scheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(DueBookDimens.IconMedium)
                )
            }
        }
    }
}

@Composable
private fun SegmentedFilterItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val itemShape = RoundedCornerShape(DueBookDimens.RadiusSmall - 1.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else Color.Transparent,
        label = "seg_filter_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) scheme.primary.copy(alpha = 0.40f) else Color.Transparent,
        label = "seg_filter_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        label = "seg_filter_fg"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .pressBounceClickable(scaleDown = 0.96f, role = Role.Tab, onClick = onClick)
            .clip(itemShape)
            .background(bg)
            .border(1.dp, border, itemShape)
            .padding(horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TotalDueHeroCard(ledgers: List<Ledger>) {
    val finance = LocalFinanceColors.current
    val summary = remember(ledgers) { LedgerSummary.from(ledgers) }
    val heroShape = RoundedCornerShape(DueBookDimens.RadiusCard)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(finance.heroStart, finance.heroEnd)
                )
            )
            .border(1.dp, finance.heroAccent.copy(alpha = 0.28f), heroShape)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.total_outstanding_due),
                    style = MaterialTheme.typography.labelLarge,
                    color = finance.onHero.copy(alpha = 0.90f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                        .background(finance.heroAccent.copy(alpha = 0.16f))
                        .border(
                            1.dp,
                            finance.heroAccent.copy(alpha = 0.45f),
                            RoundedCornerShape(DueBookDimens.RadiusSmall)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${summary.activeAccountsCount} active",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = finance.heroAccent
                    )
                }
            }

            AnimatedContent(
                targetState = Money.formatAmount(summary.totalDuePaisa),
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 3 }) togetherWith
                        (fadeOut() + slideOutVertically { -it / 3 })
                },
                label = "hero_total_anim"
            ) { formattedTotal ->
                Text(
                    text = formattedTotal,
                    style = MoneyHeroStyle,
                    color = finance.onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DueBookDimens.ItemSpacing)
            ) {
                HeroMiniStat(
                    label = "Total Billed",
                    value = Money.formatAmount(summary.totalBilledPaisa),
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = "Total Paid",
                    value = Money.formatAmount(summary.totalPaidPaisa),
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
    val finance = LocalFinanceColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(
                1.dp,
                finance.onHero.copy(alpha = 0.12f),
                RoundedCornerShape(DueBookDimens.RadiusSmall)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = finance.onHero.copy(alpha = 0.88f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = finance.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LedgerCard(
    ledger: Ledger,
    onClick: () -> Unit
) {
    val finance = LocalFinanceColors.current
    val balancePaisa = ledger.currentBalancePaisa
    val status = ledger.balanceStatus

    val amountColor = when (status) {
        BalanceStatus.DUE -> finance.dueText
        BalanceStatus.ADVANCE -> finance.paidText
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusBadgeFg = when (status) {
        BalanceStatus.DUE -> finance.onDueContainer
        BalanceStatus.ADVANCE -> finance.onPaidContainer
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when (status) {
        BalanceStatus.DUE -> "Due"
        BalanceStatus.ADVANCE -> "Advance"
        BalanceStatus.SETTLED -> "Paid"
    }
    val iconBg = when (status) {
        BalanceStatus.DUE -> finance.dueContainer
        BalanceStatus.ADVANCE -> finance.paidContainer
        BalanceStatus.SETTLED -> MaterialTheme.colorScheme.surfaceVariant
    }

    DueBookCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_card_${ledger.id}")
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
                    .size(40.dp)
                    .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ledger.category.icon(),
                    contentDescription = ledger.category.label,
                    tint = statusBadgeFg,
                    modifier = Modifier.size(DueBookDimens.IconMedium)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = ledger.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(ledger.category.label)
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

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = Money.formatAmount(abs(balancePaisa)),
                    style = MoneyCardStyle,
                    color = amountColor,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(iconBg)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusBadgeFg
                    )
                }
            }

            Icon(
                imageVector = AppIcons.CaretRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(DueBookDimens.IconSmall)
            )
        }
    }
}
