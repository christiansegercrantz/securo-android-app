package com.usesecuro.feature.onboarding.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.usesecuro.core.designsystem.R as DesignR
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.feature.onboarding.ui.OnboardingAction
import com.usesecuro.feature.onboarding.ui.OnboardingUiState
import com.usesecuro.feature.onboarding.ui.R

/**
 * The first screen on builds with a default server. Most people have a hosted account, so signing
 * in to it is the one filled button; a server of one's own is the quieter way below it.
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
