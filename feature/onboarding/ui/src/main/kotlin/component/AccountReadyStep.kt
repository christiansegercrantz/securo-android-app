package com.usesecuro.feature.onboarding.ui.component

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.feature.onboarding.ui.OnboardingAction
import com.usesecuro.feature.onboarding.ui.OnboardingUiState
import com.usesecuro.feature.onboarding.ui.R

/**
 * The account is open. The one thing left is the password, set from the link in the e-mail, so the
 * first button opens the e-mail app and signing in waits below it.
 */
@Composable
internal fun AccountReadyStep(
    state: OnboardingUiState.AccountReady,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dims = MaterialTheme.dims
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dims.spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // An icon in a filled circle, not a badge: nothing to read, only the sign that mail went out.
        Box(
            modifier = Modifier
                .size(dims.avatar.huge)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MarkEmailRead,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        StepHeader(
            title = stringResource(R.string.feature_onboarding_ui_ready_title),
            body = stringResource(R.string.feature_onboarding_ui_ready_body, state.email),
        )
        Button(
            onClick = {
                try {
                    context.startActivity(
                        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } catch (_: ActivityNotFoundException) {
                    // No e-mail app: the link opens wherever they read mail; signing in stays below.
                }
            },
            enabled = !state.isConnecting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.feature_onboarding_ui_ready_open_email))
        }
        TextButton(
            onClick = { onAction(OnboardingAction.SignInToDefaultServer) },
            enabled = !state.isConnecting,
        ) {
            Text(stringResource(R.string.feature_onboarding_ui_ready_sign_in))
        }
    }
}

@PreviewLightDark
@Composable
private fun AccountReadyStepPreview() {
    SecuroTheme {
        Surface {
            AccountReadyStep(OnboardingUiState.AccountReady(email = "alex@example.com"), onAction = {})
        }
    }
}
