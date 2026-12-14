package com.usesecuro.feature.onboarding.ui

import com.usesecuro.core.common.time.DayClock
import com.usesecuro.core.testing.files.FakeDocumentFiles
import com.usesecuro.core.testing.util.MainDispatcherRule
import com.usesecuro.feature.onboarding.repositoryapi.BillingCycle
import com.usesecuro.feature.onboarding.repositoryapi.OfferResult
import com.usesecuro.feature.onboarding.repositoryapi.SubscribeResult
import com.usesecuro.feature.onboarding.testing.FakeOnboardingRepository
import com.usesecuro.feature.onboarding.testing.FakeSubscriptionStore
import com.usesecuro.feature.onboarding.ui.OnboardingUiState.AccountReady
import com.usesecuro.feature.onboarding.ui.OnboardingUiState.Email
import com.usesecuro.feature.onboarding.ui.OnboardingUiState.Plans
import com.usesecuro.feature.onboarding.ui.OnboardingUiState.Welcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Optional

class SubscribeFlowTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeOnboardingRepository()
    private val store = FakeSubscriptionStore()
    private val today = LocalDate(2026, 12, 14)

    private fun viewModel(
        server: String = "https://homolog.usesecuro.com",
        withStore: Boolean = true,
    ) = OnboardingViewModel(
        repository,
        FakeDocumentFiles(),
        DefaultServer.from(server),
        if (withStore) Optional.of(store) else Optional.empty(),
        DayClock { today },
    )

    private fun OnboardingViewModel.toEmail(email: String = "ana@example.com"): OnboardingViewModel = apply {
        onAction(OnboardingAction.StartSubscription)
        onAction(OnboardingAction.ContinueToEmail)
        onAction(OnboardingAction.EmailChanged(email))
    }

    @Test
    fun buildWithoutStoreOnlySignsIn() {
        val vm = viewModel(withStore = false)

        assertEquals(Welcome(), vm.uiState.value)
        vm.onAction(OnboardingAction.StartSubscription)
        assertEquals(Welcome(), vm.uiState.value)
    }

    @Test
    fun welcomeNamesTheFreeDaysOfTheOffer() {
        assertEquals(Welcome(canSubscribe = true, trialDays = 33), viewModel().uiState.value)
    }

    @Test
    fun plansOpenWithLargerPlanAnnualAndFirstChargeDate() {
        val vm = viewModel()

        vm.onAction(OnboardingAction.StartSubscription)

        val plans = vm.uiState.value as Plans
        assertEquals("completo", plans.selectedPlanId)
        assertEquals(BillingCycle.ANNUAL, plans.cycle)
        assertEquals(LocalDate(2027, 1, 16), plans.firstCharge)
    }

    @Test
    fun choosingPlanAndCycleCarriesToThePurchase() {
        val vm = viewModel()
        vm.onAction(OnboardingAction.StartSubscription)
        vm.onAction(OnboardingAction.PlanSelected("essencial"))
        vm.onAction(OnboardingAction.CycleSelected(BillingCycle.MONTHLY))
        vm.onAction(OnboardingAction.ContinueToEmail)
        vm.onAction(OnboardingAction.EmailChanged(" ana@example.com "))

        vm.onAction(OnboardingAction.Pay)

        assertEquals(listOf(Triple("essencial", BillingCycle.MONTHLY, "ana@example.com")), store.purchases)
        assertEquals(AccountReady(email = "ana@example.com"), vm.uiState.value)
    }

    @Test
    fun invalidEmailNeverOpensThePaymentSheet() {
        val vm = viewModel().toEmail("ana@")

        vm.onAction(OnboardingAction.Pay)

        assertTrue((vm.uiState.value as Email).invalid)
        assertTrue(store.purchases.isEmpty())
        // Typing again clears the error.
        vm.onAction(OnboardingAction.EmailChanged("ana@example.com"))
        assertEquals(false, (vm.uiState.value as Email).invalid)
    }

    @Test
    fun emailStepLocksWhilePaying() {
        val vm = viewModel().toEmail()
        store.subscribeGate = CompletableDeferred()

        vm.onAction(OnboardingAction.Pay)
        assertTrue((vm.uiState.value as Email).isPaying)
        vm.onAction(OnboardingAction.Back)
        vm.onAction(OnboardingAction.EmailChanged("other@example.com"))
        vm.onAction(OnboardingAction.Pay)
        assertEquals("ana@example.com", (vm.uiState.value as Email).email)
        assertEquals(1, store.purchases.size)

        store.subscribeGate!!.complete(Unit)
        assertEquals(AccountReady(email = "ana@example.com"), vm.uiState.value)
    }

    @Test
    fun takenEmailOffersToSignInToIt() {
        val vm = viewModel().toEmail()
        store.nextSubscribeResult = SubscribeResult.EmailTaken

        vm.onAction(OnboardingAction.Pay)
        assertTrue((vm.uiState.value as Email).emailTaken)

        vm.onAction(OnboardingAction.SignInToDefaultServer)
        assertEquals(OnboardingUiState.Completed, vm.uiState.value)
    }

    @Test
    fun takenEmailCanBeChanged() {
        val vm = viewModel().toEmail()
        store.nextSubscribeResult = SubscribeResult.EmailTaken
        vm.onAction(OnboardingAction.Pay)

        vm.onAction(OnboardingAction.DismissPaymentProblem)

        val step = vm.uiState.value as Email
        assertEquals(false, step.emailTaken)
        assertEquals("ana@example.com", step.email)
    }

    @Test
    fun closingThePaymentSheetKeepsTheEmailStepQuietly() {
        val vm = viewModel().toEmail()
        store.nextSubscribeResult = SubscribeResult.Canceled

        vm.onAction(OnboardingAction.Pay)

        val step = vm.uiState.value as Email
        assertEquals(false, step.isPaying)
        assertEquals(false, step.paymentFailed)
    }

    @Test
    fun failedPaymentSaysSoAndCanBeTriedAgain() {
        val vm = viewModel().toEmail()
        store.nextSubscribeResult = SubscribeResult.Failed
        vm.onAction(OnboardingAction.Pay)
        assertTrue((vm.uiState.value as Email).paymentFailed)

        vm.onAction(OnboardingAction.DismissPaymentProblem)
        store.nextSubscribeResult = null
        vm.onAction(OnboardingAction.Pay)

        assertEquals(AccountReady(email = "ana@example.com"), vm.uiState.value)
    }

    @Test
    fun backWalksEmailToPlansToWelcome() {
        val vm = viewModel().toEmail()
        vm.onAction(OnboardingAction.Back)
        assertTrue(vm.uiState.value is Plans)

        vm.onAction(OnboardingAction.Back)
        assertEquals(Welcome(canSubscribe = true, trialDays = 33), vm.uiState.value)
    }

    @Test
    fun unavailableOfferShowsRetry() {
        store.nextOffer = OfferResult.Unavailable
        val vm = viewModel()
        assertEquals(Welcome(canSubscribe = true), vm.uiState.value)

        vm.onAction(OnboardingAction.StartSubscription)
        assertEquals(Plans(unavailable = true), vm.uiState.value)

        store.nextOffer = OfferResult.Ready(FakeSubscriptionStore.SampleOffer)
        vm.onAction(OnboardingAction.StartSubscription)
        assertEquals("completo", (vm.uiState.value as Plans).selectedPlanId)
    }

    @Test
    fun signInFromReadyScreenOpensTheAccount() {
        val vm = viewModel().toEmail()
        vm.onAction(OnboardingAction.Pay)

        vm.onAction(OnboardingAction.SignInToDefaultServer)

        assertEquals(OnboardingUiState.Completed, vm.uiState.value)
    }
}
