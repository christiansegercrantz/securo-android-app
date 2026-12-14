package com.usesecuro.feature.onboarding.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.usesecuro.core.designsystem.R as DesignR
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.feature.onboarding.ui.OnboardingAction
import com.usesecuro.feature.onboarding.ui.OnboardingUiState
import com.usesecuro.feature.onboarding.ui.R

/**
 * The first screen on builds with a default server. Most people have a hosted account, so signing
 * in to it is the one filled button; a server of one's own is the quieter way below it. On store
 * builds the screen sells: what Securo does, how many people use it and why it can be trusted, each
 * one true and checkable, between the title and the decision.
 */
@Composable
internal fun WelcomeStep(
    state: OnboardingUiState.Welcome,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dims = MaterialTheme.dims
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dims.spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The title names Securo, so the logo is decorative.
        Image(
            painter = painterResource(DesignR.drawable.core_designsystem_securo_logo),
            contentDescription = null,
            modifier = Modifier.width(dims.component.logo),
        )
        if (state.canSubscribe) {
            // Sold in a store: most people here have no account yet, so trying it is the filled
            // button, and the free days are in its words, where the decision is made.
            Text(
                text = stringResource(R.string.feature_onboarding_ui_welcome_sell_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            // What Securo does as three scannable lines with icons, where a paragraph was: people
            // deciding whether to try an app skim, they don't read.
            Column(
                modifier = Modifier.padding(vertical = dims.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(dims.spacing.m),
            ) {
                BenefitRow(Icons.Rounded.AccountBalance, stringResource(R.string.feature_onboarding_ui_benefit_banks))
                BenefitRow(Icons.Rounded.PieChart, stringResource(R.string.feature_onboarding_ui_benefit_spending))
                BenefitRow(
                    Icons.Rounded.NotificationsActive,
                    stringResource(R.string.feature_onboarding_ui_benefit_alerts),
                )
            }
            PeopleProof()
            Button(
                onClick = { onAction(OnboardingAction.StartSubscription) },
                enabled = !state.isConnecting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (state.trialDays > 0) {
                        stringResource(R.string.feature_onboarding_ui_welcome_try_free, state.trialDays)
                    } else {
                        stringResource(R.string.feature_onboarding_ui_welcome_create_account)
                    },
                )
            }
            OutlinedButton(
                onClick = { onAction(OnboardingAction.SignInToDefaultServer) },
                enabled = !state.isConnecting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.feature_onboarding_ui_welcome_have_account))
            }
            TrustBadges(Modifier.padding(top = dims.spacing.xs))
        } else {
            StepHeader(
                title = stringResource(R.string.feature_onboarding_ui_welcome_title),
                body = stringResource(R.string.feature_onboarding_ui_welcome_body),
            )
            Button(
                onClick = { onAction(OnboardingAction.SignInToDefaultServer) },
                enabled = !state.isConnecting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.feature_onboarding_ui_welcome_sign_in))
            }
        }
        TextButton(
            onClick = { onAction(OnboardingAction.UseOwnServer) },
            enabled = !state.isConnecting,
        ) {
            Text(stringResource(R.string.feature_onboarding_ui_welcome_own_server))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeStepPreview() {
    SecuroTheme {
        WelcomeStep(state = OnboardingUiState.Welcome(), onAction = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeStepSellingPreview() {
    SecuroTheme {
        WelcomeStep(state = OnboardingUiState.Welcome(canSubscribe = true, trialDays = 33), onAction = {})
    }
}
