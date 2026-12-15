package com.usesecuro.core.ui.topbar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.usesecuro.core.designsystem.R as DesignR
import com.usesecuro.core.designsystem.theme.SecuroTheme
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.core.ui.R
import com.usesecuro.core.ui.profile.LocalProfileAvatar
import com.usesecuro.core.ui.profile.ProfileAvatarState

/**
 * The title of the app's home screen: the search, already open as a field, with the
 * Securo mark at its start.
 *
 * Home is where the app opens and returns, so it carries the brand and the most common way out of
 * it: a field that reads as one invites the search more than a magnifier among the bar's icons, and
 * the bar doesn't need a third label for the same place (the bar's tab says Home and the pager
 * Dashboard). Tapping it opens the search screen, whose field starts at the same place. Without
 * search (no transactions module, or before the shell provides it) the mark stays alone, as the
 * screen's heading [screenTitle].
 */
@Composable
fun HomeSearchField(screenTitle: String, modifier: Modifier = Modifier) {
    val onSearch = LocalProfileAvatar.current?.onSearch
    if (onSearch == null) {
        SecuroMark(
            modifier = modifier.clearAndSetSemantics {
                contentDescription = screenTitle
                heading()
            },
        )
        return
    }
    val label = stringResource(R.string.core_ui_search_field)
    Surface(
        onClick = onSearch,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(end = MaterialTheme.dims.spacing.xs)
            .height(SearchFieldHeight)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.dims.spacing.s),
            modifier = Modifier.padding(horizontal = MaterialTheme.dims.spacing.l),
        ) {
            // The same size as the mark on Home's tab below (a standard icon's box), so the two read
            // as one brand and the mark leads the word instead of outweighing it.
            Icon(
                painterResource(DesignR.drawable.core_designsystem_securo_logo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(MaterialTheme.dims.icon.large).clearAndSetSemantics {},
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** The Securo mark in the workspace color, at icon size: the display settings don't enlarge it. */
@Composable
private fun SecuroMark(modifier: Modifier = Modifier) {
    Icon(
        painterResource(DesignR.drawable.core_designsystem_securo_logo),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .height(MaterialTheme.dims.icon.mediumLarge)
            .aspectRatio(SECURO_MARK_ASPECT),
    )
}

/** The field's height: a comfortable tap target that still fits the bar beside the avatar. */
private val SearchFieldHeight = 44.dp

/** The Securo mark's width ÷ height (the logo drawable's viewport, 58 × 44). */
internal const val SECURO_MARK_ASPECT = 58f / 44f

@PreviewLightDark
@Composable
private fun HomeTopAppBarPreview() {
    SecuroTheme {
        CompositionLocalProvider(
            LocalProfileAvatar provides ProfileAvatarState("AS", workspaceName = "Personal", onSearch = {}) {},
        ) {
            SecuroTopAppBar(
                title = { HomeSearchField(screenTitle = "Dashboard") },
                showProfile = true,
                showWorkspace = false,
            )
        }
    }
}
