package com.usesecuro.feature.onboarding.ui

import com.usesecuro.feature.onboarding.repositoryapi.BillingCycle
import com.usesecuro.feature.onboarding.repositoryapi.Offer
import com.usesecuro.feature.onboarding.repositoryapi.OfferPlan
import com.usesecuro.feature.onboarding.repositoryapi.PlanPrice

/** The personal plans at the site's prices, with the 33-day trial, for previews and screenshots. */
internal val PreviewOffer = Offer(
    trialDays = 33,
    plans = listOf(
        OfferPlan(
            id = "essencial",
            name = "Securo Essencial",
            monthly = PlanPrice(BillingCycle.MONTHLY, "R$ 35,00", "R$ 35,00"),
            annual = PlanPrice(BillingCycle.ANNUAL, "R$ 360,00", "R$ 30,00"),
            annualSavingsPercent = 14,
        ),
        OfferPlan(
            id = "completo",
            name = "Securo Completo",
            monthly = PlanPrice(BillingCycle.MONTHLY, "R$ 75,00", "R$ 75,00"),
            annual = PlanPrice(BillingCycle.ANNUAL, "R$ 780,00", "R$ 65,00"),
            annualSavingsPercent = 13,
        ),
    ),
)
