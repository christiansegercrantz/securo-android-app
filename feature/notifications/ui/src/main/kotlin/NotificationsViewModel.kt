package com.usesecuro.feature.notifications.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.usesecuro.feature.budgets.navigation.BudgetsKey
import com.usesecuro.feature.connections.navigation.ConnectionsKey
import com.usesecuro.feature.groups.navigation.GroupDetailKey
import com.usesecuro.feature.invoices.navigation.InvoiceDetailKey
import com.usesecuro.feature.notifications.repositoryapi.AppNotification
import com.usesecuro.feature.notifications.repositoryapi.NotificationDetails
import com.usesecuro.feature.notifications.repositoryapi.NotificationsError
import com.usesecuro.feature.notifications.repositoryapi.NotificationsRepository
import com.usesecuro.feature.recurring.navigation.RecurringKey
import com.usesecuro.feature.rules.navigation.RulesQueueKey
import com.usesecuro.feature.settings.navigation.BackupsKey
import com.usesecuro.feature.transactions.navigation.FlaggedTransactionsKey
import com.usesecuro.feature.transactions.navigation.UncategorizedTransactionsKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class NotificationsViewModel @Inject constructor(
    private val repository: NotificationsRepository,
) : ViewModel() {

    /** A refresh is on its way (the screen opening, or a pull): a second one waits for it. */
    private var loading = false

    /** The user pulled to refresh: only then does the list show the spinner. */
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<NotificationsError?>(null)

    val uiState: StateFlow<NotificationsUiState> = combine(
        repository.observeNotifications(),
        refreshing,
        error,
    ) { notifications, refreshing, error ->
        NotificationsUiState(notifications = notifications, isRefreshing = refreshing, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), NotificationsUiState())

    // Opening the screen refreshes quietly: the cached list is already there, and a spinner on
    // every visit reads as "something is wrong". The spinner answers a pull, and only a pull.
    init {
        refresh(byUser = false)
    }

    fun onAction(action: NotificationsAction) {
        when (action) {
            NotificationsAction.Refresh -> refresh(byUser = true)
            NotificationsAction.MarkAllRead -> viewModelScope.launch { error.value = repository.markAllRead() }
            NotificationsAction.DismissError -> error.value = null
        }
    }

    /**
     * Marks [notification] read (in the background) and says where it is fixed: the screen to open,
     * or `null` for a kind with no screen in the app (a kind newer than the app).
     */
    fun open(notification: AppNotification): NavKey? {
        if (!notification.isRead) {
            viewModelScope.launch { repository.markRead(notification.id)?.let { failure -> error.value = failure } }
        }
        return targetOf(notification.details)
    }

    private fun targetOf(details: NotificationDetails): NavKey? = when (details) {
        is NotificationDetails.ConnectionError -> ConnectionsKey
        is NotificationDetails.RecurringFailed -> RecurringKey
        // A section's first screen: the app shows that section instead of stacking it here.
        is NotificationDetails.BudgetThreshold -> BudgetsKey
        // Overdue flags can be in any month: all flagged transactions on the phone.
        is NotificationDetails.FlagsOverdue -> FlaggedTransactionsKey
        // Pending matches are decided on the rules' Queue tab, like the web's /rules?tab=queue.
        is NotificationDetails.ReconciliationPending -> RulesQueueKey
        is NotificationDetails.InvoiceOverdue -> InvoiceDetailKey(details.invoiceId)
        is NotificationDetails.GroupExpense -> GroupDetailKey(details.groupId)
        is NotificationDetails.GroupSettlement -> GroupDetailKey(details.groupId)
        // Where backups are run and scheduled, like the web's /backups.
        is NotificationDetails.BackupFailed -> BackupsKey
        // The agent's suggestions sit on the web's Rules queue; on the phone they are decided where
        // the transactions without a category are.
        is NotificationDetails.CategorySuggestions -> UncategorizedTransactionsKey
        is NotificationDetails.RecurringDetected -> RecurringKey
        // Connections are removed on the phone; the other limits are workspaces and members, on the web.
        is NotificationDetails.QuotaExcess ->
            ConnectionsKey.takeIf { details.counters.any { it.counter == BANK_CONNECTIONS && it.excess > 0 } }
        // Taking a backup to keep is what is left to do before the day, like the web's /backups.
        is NotificationDetails.AccountClosing -> BackupsKey
        // Routines live with the agents, which are set up on the web only.
        is NotificationDetails.AgentRoutine -> null
        NotificationDetails.Unknown -> null
    }

    private fun refresh(byUser: Boolean) {
        // A pull during the quiet refresh shows the spinner until that one ends.
        if (byUser) refreshing.value = true
        if (loading) return
        loading = true
        viewModelScope.launch {
            error.value = repository.refresh()
            loading = false
            refreshing.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val BANK_CONNECTIONS = "max_bank_connections"
    }
}
