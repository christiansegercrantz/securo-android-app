package com.usesecuro.feature.connections.ui.connect

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import com.usesecuro.core.testing.util.MainDispatcherRule
import com.usesecuro.feature.connections.repositoryapi.ConnectFlow
import com.usesecuro.feature.connections.repositoryapi.ConnectionsError
import com.usesecuro.feature.connections.repositoryapi.ConnectionsResult
import com.usesecuro.feature.connections.repositoryapi.WidgetSession
import com.usesecuro.feature.connections.testing.FakeConnectionsRepository
import com.usesecuro.feature.connections.testing.FakeConnectionsRepository.Companion.ENABLE_BANKING
import com.usesecuro.feature.connections.testing.FakeConnectionsRepository.Companion.PLUGGY
import com.usesecuro.feature.connections.testing.FakeConnectionsRepository.Companion.SIMPLEFIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectBankViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeConnectionsRepository()

    @Test
    fun onlyProvidersSetUpOnTheServerAreOffered() = runTest {
        repository.providersResult = ConnectionsResult.Success(listOf(SIMPLEFIN, PLUGGY.copy(configured = false)))
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        assertEquals(listOf(SIMPLEFIN), viewModel.uiState.value.providers)
        // The only one opens straight away: a list of one is a tap for nothing.
        assertEquals(ConnectStep.Token(SIMPLEFIN), viewModel.uiState.value.step)
    }

    @Test
    fun aTokenConnectsAndClosesTheScreen() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        viewModel.choose(SIMPLEFIN)
        viewModel.setToken(" abc ")
        viewModel.setSyncAssets(false)
        viewModel.connectWithToken()
        advanceUntilIdle()

        assertEquals(listOf(Triple("simplefin", " abc ", null)), repository.tokens)
        assertTrue(viewModel.uiState.value.connected)
        assertEquals("", viewModel.uiState.value.token)
    }

    @Test
    fun aRefusedTokenStaysWithItsReason() = runTest {
        repository.tokenResult = ConnectionsResult.Failure(ConnectionsError.TOKEN_USED)
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        viewModel.choose(SIMPLEFIN)
        viewModel.setToken("abc")
        viewModel.connectWithToken()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.connected)
        assertEquals(ConnectionsError.TOKEN_USED, viewModel.uiState.value.failure)
    }

    @Test
    fun renewingOpensStraightOnTheTokenAndBackLeaves() = runTest {
        val viewModel = ConnectBankViewModel("simplefin", "c7", repository)
        advanceUntilIdle()

        assertEquals(ConnectStep.Token(SIMPLEFIN, "c7"), viewModel.uiState.value.step)
        viewModel.setToken("new")
        viewModel.connectWithToken()
        advanceUntilIdle()
        assertEquals("c7", repository.tokens.single().third)
        assertFalse(viewModel.stepBack())
    }

    @Test
    fun aBankIsPickedByCountryAndItsPageOpensInTheBrowser() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        viewModel.choose(ENABLE_BANKING)
        advanceUntilIdle()
        assertEquals(listOf("FI", "DE"), viewModel.uiState.value.countries)

        viewModel.chooseCountry("FI")
        advanceUntilIdle()
        viewModel.searchBanks("nórdea")
        val bank = viewModel.uiState.value.shownBanks!!.single()
        assertEquals("Nordea", bank.name)

        viewModel.chooseBank(bank)
        advanceUntilIdle()
        assertEquals(listOf("FI" to bank), repository.consents)
        assertEquals("https://bank.example/consent", viewModel.uiState.value.openUrl)
        assertEquals(ConnectStep.InBrowser(ENABLE_BANKING, "Nordea"), viewModel.uiState.value.step)

        viewModel.urlOpened(opened = true)
        assertNull(viewModel.uiState.value.openUrl)
        assertTrue(viewModel.stepBack())
        assertEquals(ConnectStep.ChooseProvider, viewModel.uiState.value.step)
    }

    @Test
    fun aProviderTheAppDoesntKnowPointsToTheWeb() = runTest {
        val other = PLUGGY.copy(name = "plaid", flow = ConnectFlow.UNKNOWN)
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        viewModel.choose(other)
        assertEquals(ConnectStep.WebOnly(other), viewModel.uiState.value.step)
        viewModel.openWeb()
        assertEquals("https://securo.example/accounts", viewModel.uiState.value.openUrl)
    }

    @Test
    fun pluggysWindowOpensWithAFreshToken() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        viewModel.choose(PLUGGY)
        advanceUntilIdle()

        assertEquals(listOf("pluggy" to null), repository.widgetSessions)
        assertEquals(ConnectStep.Widget(PLUGGY, session = WidgetSession("connect-token")), viewModel.uiState.value.step)
    }

    @Test
    fun theOnlyProviderOpensStraightAwayAndBackLeaves() = runTest {
        repository.providersResult = ConnectionsResult.Success(listOf(PLUGGY, SIMPLEFIN.copy(configured = false)))
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.step is ConnectStep.Widget)
        assertFalse(viewModel.onWidgetEvent(PluggyEvent.Close))
    }

    @Test
    fun closingTheWindowGoesBackToTheProviders() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()
        viewModel.choose(PLUGGY)
        advanceUntilIdle()

        assertTrue(viewModel.onWidgetEvent(PluggyEvent.Close))
        assertEquals(ConnectStep.ChooseProvider, viewModel.uiState.value.step)
    }

    @Test
    fun aConnectedItemIsSavedAndClosesTheScreen() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()
        viewModel.choose(PLUGGY)
        advanceUntilIdle()

        viewModel.onWidgetEvent(PluggyEvent.Success("item-1"))
        advanceUntilIdle()

        assertEquals(listOf(Triple("item-1", true, null)), repository.widgetItems)
        assertTrue(viewModel.uiState.value.connected)
    }

    @Test
    fun anItemSecuroDidntSaveIsSentAgainOnRetry() = runTest {
        repository.widgetItemResult = ConnectionsResult.Failure(ConnectionsError.SERVER_ERROR)
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()
        viewModel.choose(PLUGGY)
        advanceUntilIdle()

        viewModel.onWidgetEvent(PluggyEvent.Success("item-1"))
        advanceUntilIdle()
        assertEquals(ConnectionsError.SERVER_ERROR, viewModel.uiState.value.failure)
        assertEquals("item-1", viewModel.uiState.value.pendingItemId)

        repository.widgetItemResult = null
        viewModel.saveWidgetItem()
        advanceUntilIdle()

        assertEquals(listOf("item-1", "item-1"), repository.widgetItems.map { it.first })
        assertTrue(viewModel.uiState.value.connected)
    }

    @Test
    fun renewingOpensTheWindowOnTheConnection() = runTest {
        repository.widgetResult = ConnectionsResult.Success(WidgetSession("t", updateItemId = "item-7"))
        val viewModel = ConnectBankViewModel("pluggy", "c3", repository)
        advanceUntilIdle()

        assertEquals(ConnectStep.Widget(PLUGGY, "c3", WidgetSession("t", "item-7")), viewModel.uiState.value.step)
        viewModel.onWidgetEvent(PluggyEvent.Success("item-7"))
        advanceUntilIdle()

        assertEquals(listOf(Triple("item-7", null, "c3")), repository.widgetItems)
        assertFalse(viewModel.stepBack())
    }

    @Test
    fun aWindowThatCantStartShowsRetry() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()
        viewModel.choose(PLUGGY)
        advanceUntilIdle()

        // Connect's own messages (a wrong password) stay in the window.
        viewModel.onWidgetEvent(PluggyEvent.Error(null))
        assertNull(viewModel.uiState.value.failure)
        viewModel.onWidgetEvent(PluggyEvent.Error("CONNECT_CONFIG_UNAVAILABLE"))
        assertEquals(ConnectionsError.WIDGET_UNAVAILABLE, viewModel.uiState.value.failure)

        viewModel.loadWidget()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.failure)
        assertEquals(2, repository.widgetSessions.size)
    }

    @Test
    fun aBankPageOpensOutside() = runTest {
        val viewModel = ConnectBankViewModel(null, null, repository)
        advanceUntilIdle()
        viewModel.choose(PLUGGY)

        viewModel.onWidgetEvent(PluggyEvent.OpenOutside("https://auth.bank.example/"))

        assertEquals("https://auth.bank.example/", viewModel.uiState.value.openUrl)
    }
}
