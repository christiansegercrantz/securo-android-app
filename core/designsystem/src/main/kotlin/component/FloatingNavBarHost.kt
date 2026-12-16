package com.usesecuro.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.usesecuro.core.designsystem.theme.EffectsMotion
import com.usesecuro.core.designsystem.theme.dims

/**
 * The screens under the floating section bar, as on phones: [content] fills the window and scrolls
 * behind the bar, which floats at the bottom, above the system navigation bar, as frosted glass
 * (the content behind it blurred). The bar fades in and out with [showBar].
 *
 * The app shell lays out its phone windows with it, and the screenshot tests draw the main screens
 * with it, so both show the same bar.
 */
@Composable
fun FloatingNavBarHost(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showBar: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    val dims = MaterialTheme.dims
    // The screens behind the floating bar, which shows them blurred (frosted glass).
    val backdrop = rememberGlassBackdrop()
    // Edge to edge under the bar: while it shows, the screens don't stop above the system
    // navigation bar (a strip of plain background under the floating bar); they run to the bottom
    // edge and get that height back as part of the bar's clearance (LocalFloatingNavBarInset).
    val navigationBar = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
    val navigationBarHeight = with(LocalDensity.current) { navigationBar.getBottom(this).toDp() }
    Box(modifier) {
        CompositionLocalProvider(LocalFloatingNavBarInset provides if (showBar) navigationBarHeight else 0.dp) {
            content(
                Modifier
                    .fillMaxSize()
                    .then(if (showBar) Modifier.consumeWindowInsets(navigationBar) else Modifier)
                    .glassBackdropSource(backdrop),
            )
        }

        // Only the main screens show the bar; it fades out for everything opened from them.
        AnimatedVisibility(
            visible = showBar,
            enter = fadeIn(EffectsMotion.fade),
            exit = fadeOut(EffectsMotion.fadeOut),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SecuroFloatingNavBar(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = dims.spacing.l, vertical = dims.layout.floatingNavBarMargin),
                backdrop = backdrop,
            )
        }
    }
}
