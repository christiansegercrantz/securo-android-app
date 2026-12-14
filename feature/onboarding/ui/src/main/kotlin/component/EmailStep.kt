package com.usesecuro.feature.onboarding.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.core.ui.dialog.SecuroAlertDialog
import com.usesecuro.core.ui.form.SecuroTextField
import com.usesecuro.core.ui.form.rememberAutoFocus
import com.usesecuro.feature.onboarding.repositoryapi.BillingCycle
import com.usesecuro.feature.onboarding.ui.OnboardingAction
import com.usesecuro.feature.onboarding.ui.OnboardingUiState
import com.usesecuro.feature.onboarding.ui.PreviewOffer
import com.usesecuro.feature.onboarding.ui.R

/**
 * The e-mail the account opens with, the last thing asked before the store's payment sheet. One
 * field: the password is set later from the e-mail, which also proves the address is theirs.
 */
@Composable
internal fun EmailStep(
    state: OnboardingUiState.Email,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dims = MaterialTheme.dims
    val plan = state.plans.selectedPlan
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dims.spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StepHeader(
            title = stringResource(R.string.feature_onboarding_ui_email_title),
            body = stringResource(R.string.feature_onboarding_ui_email_body),
        )
        val autoFocus = rememberAutoFocus()
        SecuroTextField(
            value = state.email,
            onValueChange = { onAction(OnboardingAction.EmailChanged(it)) },
            label = { Text(stringResource(R.string.feature_onboarding_ui_email_label)) },
            isError = state.invalid,
            enabled = !state.isPaying,
            supportingText = if (state.invalid) {
                { Text(stringResource(R.string.feature_onboarding_ui_email_invalid)) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onAction(OnboardingAction.Pay) }),
            modifier = Modifier.focusRequester(autoFocus).fillMaxWidth(),
        )
        Button(
            onClick = { onAction(OnboardingAction.Pay) },
            enabled = state.email.isNotBlank() && !state.isPaying,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.feature_onboarding_ui_email_continue))
        }
        // What the payment sheet is about to show, so it confirms instead of surprising.
        if (plan != null) {
            val price = plan.price(state.plans.cycle)
            Text(
                text = stringResource(
                    if (state.plans.cycle == BillingCycle.ANNUAL) {
                        R.string.feature_onboarding_ui_email_summary_annual
                    } else {
                        R.string.feature_onboarding_ui_email_summary_monthly
                    },
                    plan.name,
                    price.price,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    if (state.emailTaken) {
        // Not charged: the purchase stays unconfirmed and the store refunds it by itself.
        SecuroAlertDialog(
            title = stringResource(R.string.feature_onboarding_ui_email_taken_title),
            text = stringResource(R.string.feature_onboarding_ui_email_taken_body),
            confirmText = stringResource(R.string.feature_onboarding_ui_email_taken_sign_in),
            onConfirm = { onAction(OnboardingAction.SignInToDefaultServer) },
            onDismiss = { onAction(OnboardingAction.DismissPaymentProblem) },
            dismissText = stringResource(R.string.feature_onboarding_ui_email_taken_other),
        )
    }
    if (state.paymentFailed) {
        SecuroAlertDialog(
            title = stringResource(R.string.feature_onboarding_ui_payment_failed_title),
            text = stringResource(R.string.feature_onboarding_ui_payment_failed_body),
            confirmText = stringResource(R.string.feature_onboarding_ui_try_again),
            onConfirm = { onAction(OnboardingAction.DismissPaymentProblem) },
            onDismiss = { onAction(OnboardingAction.DismissPaymentProblem) },
            dismissText = null,
        )
    }
}

@PreviewLightDark
@Composable
private fun EmailStepPreview() {
    SecuroTheme {
        Surface {
            EmailStep(
                state = OnboardingUiState.Email(
                    plans = OnboardingUiState.Plans(offer = PreviewOffer, selectedPlanId = "completo"),
                    email = "alex@example.com",
                ),
                onAction = {},
            )
        }
    }
}
