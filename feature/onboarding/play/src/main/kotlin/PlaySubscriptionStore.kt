package com.usesecuro.feature.onboarding.play

import com.usesecuro.feature.onboarding.repositoryapi.BillingCycle
import com.usesecuro.feature.onboarding.repositoryapi.Offer
import com.usesecuro.feature.onboarding.repositoryapi.OfferPlan
import com.usesecuro.feature.onboarding.repositoryapi.OfferResult
import com.usesecuro.feature.onboarding.repositoryapi.PlanPrice
import com.usesecuro.feature.onboarding.repositoryapi.SubscribeResult
import com.usesecuro.feature.onboarding.repositoryapi.SubscriptionStore
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Sells the hosted Securo through Google Play. The site says which plans are on offer and how long
 * the free trial is; Play says what each costs in the person's own currency, and whether this
 * person can still take the trial. The person sees Play's price, the one they are charged.
 */
internal class PlaySubscriptionStore(
    private val seller: SellerApi,
    private val play: PlayStore,
    private val accountId: () -> String,
    private val locale: () -> Locale = Locale::getDefault,
) : SubscriptionStore {

    /** Play's base plan behind each plan and cycle shown, from the last offer read. */
    private var sold: Map<Pair<String, BillingCycle>, PlayBasePlan> = emptyMap()

    override suspend fun offer(): OfferResult {
        val offer = seller.offer() ?: return OfferResult.Unavailable
        val trialOfferId = offer.plans.flatMap { it.basePlans }.firstNotNullOfOrNull { it.trialOfferId }
        val basePlans = play.basePlans(offer.plans.map { it.productId }, trialOfferId)
        val found = mutableMapOf<Pair<String, BillingCycle>, PlayBasePlan>()
        val plans = offer.plans.mapNotNull { plan ->
            val monthly = plan.basePlanFor("monthly", basePlans) ?: return@mapNotNull null
            val annual = plan.basePlanFor("annual", basePlans) ?: return@mapNotNull null
            found[plan.id to BillingCycle.MONTHLY] = monthly
            found[plan.id to BillingCycle.ANNUAL] = annual
            OfferPlan(
                id = plan.id,
                name = plan.name,
                monthly = PlanPrice(BillingCycle.MONTHLY, monthly.formattedPrice, monthly.formattedPrice),
                annual = PlanPrice(BillingCycle.ANNUAL, annual.formattedPrice, perMonth(annual)),
                annualSavingsPercent = savingsPercent(monthly, annual),
            )
        }
        if (plans.isEmpty()) return OfferResult.Unavailable
        sold = found
        // The free days are promised only when Play will honour them on every plan shown: someone
        // who already had a trial is charged at once, and the screen must not say otherwise.
        val trialOnEvery = trialOfferId != null && found.values.all { it.trialOfferId == trialOfferId }
        return OfferResult.Ready(Offer(trialDays = if (trialOnEvery) offer.trialDays else 0, plans = plans))
    }

    override suspend fun subscribe(plan: OfferPlan, cycle: BillingCycle, email: String): SubscribeResult {
        val basePlan = sold[plan.id to cycle] ?: return SubscribeResult.Failed
        return when (val purchase = play.buy(basePlan, accountId())) {
            PlayPurchase.Canceled -> SubscribeResult.Canceled
            PlayPurchase.Failed, PlayPurchase.Pending -> SubscribeResult.Failed
            is PlayPurchase.Bought -> when (
                val answer = seller.subscribe(SubscribeDto(purchase.purchaseToken, email, locale = locale().toLanguageTag()))
            ) {
                is SubscribeAnswer.Opened -> SubscribeResult.Subscribed(email, answer.firstAccessToken)
                SubscribeAnswer.EmailTaken -> SubscribeResult.EmailTaken
                SubscribeAnswer.Failed -> SubscribeResult.Failed
            }
        }
    }

    private fun OfferDto.PlanDto.basePlanFor(cycle: String, offered: List<PlayBasePlan>): PlayBasePlan? {
        val id = basePlans.firstOrNull { it.cycle == cycle }?.id ?: return null
        return offered.firstOrNull { it.productId == productId && it.basePlanId == id }
    }

    private fun perMonth(annual: PlayBasePlan): String {
        val format = NumberFormat.getCurrencyInstance(locale())
        format.currency = Currency.getInstance(annual.currencyCode)
        val amount = BigDecimal.valueOf(annual.priceMicros).divide(MICROS_PER_YEAR_MONTH, 2, RoundingMode.HALF_UP)
        return format.format(amount)
    }

    private fun savingsPercent(monthly: PlayBasePlan, annual: PlayBasePlan): Int {
        if (monthly.priceMicros <= 0) return 0
        val perMonth = annual.priceMicros / MONTHS_PER_YEAR
        return ((1 - perMonth / monthly.priceMicros.toDouble()) * PERCENT).roundToInt().coerceAtLeast(0)
    }

    private companion object {
        const val MONTHS_PER_YEAR = 12.0
        const val PERCENT = 100
        val MICROS_PER_YEAR_MONTH: BigDecimal = BigDecimal.valueOf(12_000_000L)
    }
}
