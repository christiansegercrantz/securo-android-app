package com.usesecuro.feature.recurring.ui

import com.usesecuro.core.designsystem.component.floatingNavBarClearance
import androidx.compose.foundation.layout.Box
import com.usesecuro.core.ui.progress.WorkingBar
import com.usesecuro.core.designsystem.theme.listItemMotion
import com.usesecuro.core.ui.network.shouldShow
import com.usesecuro.core.ui.network.LocalOfflineNotice
import com.usesecuro.core.ui.fab.rememberExpandableFabState
import com.usesecuro.core.designsystem.component.emptyStateItem
import com.usesecuro.core.ui.fab.closesFabMenuOnOutsideTap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListScope
import com.usesecuro.core.designsystem.theme.contentWidth
import com.usesecuro.feature.recurring.repositoryapi.RecurringType
import com.usesecuro.core.ui.workspace.LocalWorkspaceAccess
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.core.ui.topbar.SecuroTopAppBar
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.usesecuro.core.ui.layout.ScrollToTopOnReselect
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import com.usesecuro.feature.recurring.ui.calendar.UpcomingActions
import com.usesecuro.feature.recurring.ui.calendar.UpcomingPane
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.WindowInsets
import com.usesecuro.core.ui.snackbar.SecuroSnackbarHost
import com.usesecuro.core.ui.snackbar.SnackbarTone
import com.usesecuro.core.ui.snackbar.showSnackbar
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.usesecuro.core.ui.refresh.SecuroPullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.usesecuro.core.designsystem.component.ShimmerList
import com.usesecuro.core.ui.fab.ExpandableFab
import com.usesecuro.core.ui.fab.SectionFabMenu
import com.usesecuro.core.ui.fab.FabAction
import com.usesecuro.feature.recurring.navigation.RecurringEditorKey

@Composable
internal fun RecurringRoute(
    onOpenEditor: (RecurringEditorKey) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    embedded: Boolean = false,
    viewModel: RecurringViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecurringScreen(
        embedded = embedded,
        uiState = uiState,
        onRefresh = { viewModel.refresh(showProgress = true) },
        onGenerate = viewModel::generateNow,
        onDiscard = viewModel::discardLocalChanges,
        onDismissMessage = viewModel::dismissMessage,
        onOpenEditor = onOpenEditor,
        onBack = onBack,
        onSelectTypeFilter = viewModel::selectTypeFilter,
        onOpenCalendar = onOpenCalendar,
        modifier = modifier,
    )
}

/** The month calendar of what the rules will create, as its own screen over the list. */
@Composable
internal fun RecurringCalendarRoute(
    onOpenEditor: (RecurringEditorKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecurringViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecurringCalendarScreen(
        uiState = uiState,
        actions = UpcomingActions(
            onSelectMonth = viewModel::selectMonth,
            onSelectDay = viewModel::selectDay,
            onRefresh = { viewModel.refresh(showProgress = true) },
            onOpenRule = { onOpenEditor(RecurringEditorKey(it)) },
        ),
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun RecurringCalendarScreen(
    uiState: RecurringUiState,
    actions: UpcomingActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            SecuroTopAppBar(
                title = stringResource(R.string.feature_recurring_ui_calendar_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        UpcomingPane(uiState, actions, Modifier.padding(padding))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecurringScreen(
    uiState: RecurringUiState,
    onRefresh: () -> Unit,
    onGenerate: () -> Unit,
    onDiscard: (String) -> Unit,
    onDismissMessage: () -> Unit,
    onOpenEditor: (RecurringEditorKey) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onSelectTypeFilter: (RecurringType) -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    /** Shown as a pane under a section's own bar (Plan), over the floating section bar. */
    embedded: Boolean = false,
) {
    val dims = MaterialTheme.dims
    val snackbarHostState = remember { SnackbarHostState() }
    val message = when {
        uiState.generated != null -> pluralStringResource(
            R.plurals.feature_recurring_ui_generated,
            uiState.generated,
            uiState.generated
        )

        uiState.error != null -> stringResource(uiState.error.messageRes)
        else -> null
    }
    // Generated transactions are done, not a failure.
    val tone = if (uiState.generated != null) SnackbarTone.Success else SnackbarTone.Error
    // The banner says the server can't be reached; this screen says it only once per outage.
    val offlineNotice = LocalOfflineNotice.current
    val offlineText = stringResource(R.string.feature_recurring_ui_error_offline)
    LaunchedEffect(message) {
        if (message != null) {
            if (offlineNotice.shouldShow(message, offlineText)) snackbarHostState.showSnackbar(message, tone)
            onDismissMessage()
        }
    }

    // A tap outside the open FAB menu closes it.
    val fabState = rememberExpandableFabState()
    Scaffold(
        modifier = modifier.closesFabMenuOnOutsideTap(fabState),
        // Embedded under the host's bar, which handles the system bars; the content and the button
        // stop above the floating section bar.
        contentWindowInsets = if (embedded) {
            WindowInsets(bottom = floatingNavBarClearance())
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        topBar = {
            if (!embedded) {
                SecuroTopAppBar(
                    title = stringResource(R.string.feature_recurring_ui_title),
                    onBack = onBack,
                )
            }
        },
        floatingActionButton = {
            val canWrite = LocalWorkspaceAccess.current.canWrite
            val generate = stringResource(R.string.feature_recurring_ui_generate)
            val add = stringResource(R.string.feature_recurring_ui_add)
            val actions = if (canWrite) {
                listOf(
                    FabAction(Icons.Rounded.Bolt, generate) { if (!uiState.isGenerating) onGenerate() },
                    FabAction(Icons.Rounded.EventRepeat, add) { onOpenEditor(RecurringEditorKey()) },
                )
            } else {
                emptyList()
            }
            // In Plan: the section's menu, with the agent.
            if (embedded) {
                SectionFabMenu(actions = actions, state = fabState)
            } else if (canWrite) {
                ExpandableFab(state = fabState, actions = actions)
            }
        },
        snackbarHost = { SecuroSnackbarHost(snackbarHostState) },
    ) { padding ->
        val presentation = uiState.presentation
        val hasRules =
            presentation != null && (presentation.active.isNotEmpty() || presentation.inactive.isNotEmpty())
        // "Generate now" lives in the FAB menu; the line over the content's top edge shows it working, in
        // Plan's pane (no bar of its own) as on the standalone screen, and takes no room.
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // One list, no second row of tabs: under Plan's Budgets · Recurring · Goals a [List |
            // Calendar] row read as another level of navigation and nested a swipe inside Plan's.
            // The calendar opens as its own screen from the button beside the filter.
            RulesList(
                uiState,
                onRefresh,
                onDiscard,
                onOpenEditor,
                onSelectTypeFilter,
                onOpenCalendar.takeIf { hasRules },
            )
            WorkingBar(uiState.isGenerating, Modifier.align(Alignment.TopCenter))
        }
    }
}

/** The rules: the monthly totals, the Income / Expenses chips, then active and inactive rules. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RulesList(
    uiState: RecurringUiState,
    onRefresh: () -> Unit,
    onDiscard: (String) -> Unit,
    onOpenEditor: (RecurringEditorKey) -> Unit,
    onSelectTypeFilter: (RecurringType) -> Unit,
    /** Opens the month calendar; `null` while there are no rules to show in it. */
    onOpenCalendar: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val dims = MaterialTheme.dims
    SecuroPullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        val presentation = uiState.presentation
        // The list's rows, under the card.
        val listContent: LazyListScope.() -> Unit = {
            when {
                presentation == null -> item(key = RulesListItem.LOADING.key) {
                    ShimmerList()
                }

                presentation.active.isEmpty() && presentation.inactive.isEmpty() -> emptyStateItem(key = RulesListItem.EMPTY.key) {
                    RecurringEmptyState(onAdd = { onOpenEditor(RecurringEditorKey()) })
                }

                else -> {
                    item(key = RulesListItem.SUMMARY.key) { SummaryCard(presentation) }
                    if (presentation.priceChanges.isNotEmpty()) {
                        item(key = RulesListItem.PRICE_CHANGES.key) {
                            PriceChangesCard(
                                presentation.priceChanges,
                                onOpen = { onOpenEditor(RecurringEditorKey(it)) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item(key = RulesListItem.TYPE_FILTER.key) {
                        TypeFilterChips(uiState.typeFilter, onSelectTypeFilter, onOpenCalendar)
                    }
                    val active =
                        presentation.active.filter { uiState.typeFilter == null || it.type == uiState.typeFilter }
                    val inactive =
                        presentation.inactive.filter { uiState.typeFilter == null || it.type == uiState.typeFilter }
                    if (active.isEmpty() && inactive.isEmpty()) {
                        item(key = RulesListItem.FILTER_EMPTY.key) {
                            Text(
                                stringResource(
                                    if (uiState.typeFilter == RecurringType.INCOME) {
                                        R.string.feature_recurring_ui_filter_no_income
                                    } else {
                                        R.string.feature_recurring_ui_filter_no_expenses
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = listItemMotion().contentWidth().padding(
                                    horizontal = dims.spacing.l,
                                    vertical = dims.spacing.xl
                                ),
                            )
                        }
                    }
                    if (active.isNotEmpty()) {
                        item(key = RulesListItem.ACTIVE_HEADER.key) { Box(listItemMotion()) { SectionHeader(R.string.feature_recurring_ui_section_active) } }
                        items(active, key = { it.id }) { rule ->
                            // Picking a type filter glides the rules that stay into place instead of jumping.
                            Box(listItemMotion()) {
                                RecurringRow(
                                    rule,
                                    onClick = { onOpenEditor(RecurringEditorKey(rule.id)) },
                                    onDiscard = { onDiscard(rule.id) }
                                )
                            }
                        }
                    }
                    if (inactive.isNotEmpty()) {
                        item(key = RulesListItem.INACTIVE_HEADER.key) { Box(listItemMotion()) { SectionHeader(R.string.feature_recurring_ui_section_inactive) } }
                        items(inactive, key = { it.id }) { rule ->
                            // Picking a type filter glides the rules that stay into place instead of jumping.
                            Box(listItemMotion()) {
                                RecurringRow(
                                    rule,
                                    onClick = { onOpenEditor(RecurringEditorKey(rule.id)) },
                                    onDiscard = { onDiscard(rule.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val noRules = presentation != null && presentation.active.isEmpty() && presentation.inactive.isEmpty()
            if (!noRules && maxWidth >= dims.layout.twoColumnMinWidth) {
                // Wide windows (a tablet in landscape): the expected amounts, the filter, then the rules
                // as square-like cards; also while they load, so the page doesn't switch layouts.
                RecurringGrid(uiState, onOpenEditor, onDiscard, onSelectTypeFilter, onOpenCalendar)
            } else {
                val listState = rememberLazyListState()
                ScrollToTopOnReselect(listState)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(bottom = dims.layout.fabClearance),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { listContent() }
            }
        }
    }
}

/** The List view's fixed rows, by key. */
private enum class RulesListItem(val key: String) {
    LOADING("loading"),
    EMPTY("empty"),
    SUMMARY("summary"),
    PRICE_CHANGES("price-changes"),
    ACTIVE_HEADER("active-header"),
    INACTIVE_HEADER("inactive-header"),
    TYPE_FILTER("type-filter"),
    FILTER_EMPTY("filter-empty"),
}
