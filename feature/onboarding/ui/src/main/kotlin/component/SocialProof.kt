package com.usesecuro.feature.onboarding.ui.component

import android.icu.text.CompactDecimalFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.feature.onboarding.ui.R

/**
 * The numbers the site shows (usesecuro.com, securo-landing): people using Securo and the Brazilian
 * banks and fintechs it connects through Open Finance, rounded down. Only true numbers go here: a
 * claim the person can't check costs more trust than it buys. Update them together with the site's.
 */
internal object SocialProofNumbers {
    const val PEOPLE = 10_000
    const val OPEN_FINANCE_BANKS = 200
}

/** The four faces of people who use Securo, the same ones as the site's. */
private val Faces = listOf(
    R.drawable.feature_onboarding_ui_face_1,
    R.drawable.feature_onboarding_ui_face_2,
    R.drawable.feature_onboarding_ui_face_3,
    R.drawable.feature_onboarding_ui_face_4,
)

/**
 * Six of the banks people in Brazil use most (Nubank, Itaú, Bradesco, Banco do Brasil, Caixa,
 * Santander), on white tiles like the site's bank strip. They illustrate; the sentence under them
 * makes the claim, so nobody reads them as the only banks that work.
 */
private val Banks = listOf(
    R.drawable.feature_onboarding_ui_bank_1,
    R.drawable.feature_onboarding_ui_bank_2,
    R.drawable.feature_onboarding_ui_bank_3,
    R.drawable.feature_onboarding_ui_bank_4,
    R.drawable.feature_onboarding_ui_bank_5,
    R.drawable.feature_onboarding_ui_bank_6,
)

/** A number the way the person's language shortens it: "10 mil", "10K", "1万". */
@Composable
private fun compact(number: Int): String {
    val locale = LocalLocale.current.platformLocale
    return remember(locale, number) {
        CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
            .apply { maximumFractionDigits = 1 }
            .format(number)
    }
}

/**
 * Faces overlapping like a crowd, each ringed in the page's colour so the overlap reads as people
 * side by side rather than a cropped picture.
 */
@Composable
internal fun FaceStack(size: Dp, modifier: Modifier = Modifier) {
    val dims = MaterialTheme.dims
    val ring = MaterialTheme.colorScheme.background
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(-size / FACE_OVERLAP_DIVISOR),
    ) {
        Faces.forEach { face ->
            Image(
                painter = painterResource(face),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .border(dims.border.selected, ring, CircleShape)
                    .padding(dims.border.thin)
                    .clip(CircleShape),
            )
        }
    }
}

/**
 * Faces and how many people use Securo, read as one sentence by screen readers. Right above the
 * button that starts the trial: seeing that many others already chose it answers "is this worth
 * it?" at the moment the person asks it.
 */
@Composable
internal fun PeopleProof(modifier: Modifier = Modifier, compactSize: Boolean = false) {
    val dims = MaterialTheme.dims
    val text = stringResource(R.string.feature_onboarding_ui_proof_people, compact(SocialProofNumbers.PEOPLE))
    val semantics = modifier.clearAndSetSemantics { contentDescription = text }
    if (compactSize) {
        // Next to the pinned button: one line, so the decision still fits on the screen.
        Row(
            modifier = semantics,
            horizontalArrangement = Arrangement.spacedBy(dims.spacing.s, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FaceStack(size = dims.avatar.tiny)
            Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    } else {
        // On the welcome screen, faces over the sentence, on the screen's centre line.
        Column(
            modifier = semantics,
            verticalArrangement = Arrangement.spacedBy(dims.spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FaceStack(size = dims.avatar.small)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The question a person asks before paying for a finance app: "will my bank work?". The logos of
 * banks they know answer it at a glance, and the sentence says how many and that the link is
 * Open Finance, the Central Bank's regulated, read-only way, which is what makes it safe to try.
 */
@Composable
internal fun BankProof(modifier: Modifier = Modifier) {
    val dims = MaterialTheme.dims
    val colors = MaterialTheme.colorScheme
    val text = stringResource(R.string.feature_onboarding_ui_proof_banks, SocialProofNumbers.OPEN_FINANCE_BANKS)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = text },
        verticalArrangement = Arrangement.spacedBy(dims.spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(dims.spacing.s, Alignment.CenterHorizontally)) {
            Banks.forEach { bank ->
                Image(
                    painter = painterResource(bank),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(dims.avatar.small)
                        .clip(MaterialTheme.shapes.small)
                        .border(dims.border.thin, colors.outlineVariant, MaterialTheme.shapes.small),
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** One thing Securo does, with its icon on a tinted tile: scanned, not read. */
@Composable
internal fun BenefitRow(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val dims = MaterialTheme.dims
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dims.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colors.primaryContainer,
            modifier = Modifier.size(dims.avatar.large),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(dims.icon.regular))
            }
        }
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
    }
}

/** How much of a face the next one covers: a third. */
private const val FACE_OVERLAP_DIVISOR = 3

@PreviewLightDark
@Composable
private fun SocialProofPreview() {
    SecuroTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.dims.spacing.l)) {
                PeopleProof()
                PeopleProof(compactSize = true)
                BankProof()
            }
        }
    }
}
