package com.usesecuro.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.usesecuro.core.designsystem.theme.dims

/**
 * The sections on medium and wide windows (tablets, foldables, desktop, a phone in landscape): a rail
 * on the start side instead of the floating pill bar, with the same [items]. Like the pill, the
 * selected section is shown by its color alone (no highlight pill), and a section's badge sits on its
 * icon. [header] sits at the top (the profile avatar, which the section top bars then leave out).
 *
 * The rail grows by the start inset (a camera cutout, a side navigation bar) instead of squeezing its
 * items into it, and on a window too short for every section they scroll rather than fall off.
 */
@Composable
fun SecuroNavigationRail(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val dims = MaterialTheme.dims
    val haptics = LocalHapticFeedback.current
    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = header,
        windowInsets = navigationRailWindowInsets,
    ) {
        // The sections sit in the middle of the rail's height, like Material's adaptive layouts.
        BoxWithConstraints(Modifier.weight(1f).width(dims.layout.navigationRailWidth)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                verticalArrangement = Arrangement.spacedBy(dims.spacing.m, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items.forEachIndexed { index, item ->
                    NavigationRailItem(
                        selected = index == selectedIndex,
                        onClick = {
                            if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(index)
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    item.badge?.takeIf { it > 0 }?.let { Badge { Text(it.toString()) } }
                                },
                            ) {
                                Icon(
                                    painterResource(if (index == selectedIndex) item.selectedIcon else item.icon),
                                    contentDescription = null,
                                    // Same size as the floating bar's: the Home mark's own artwork is larger.
                                    modifier = Modifier.size(dims.icon.large),
                                )
                            }
                        },
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = NAV_INDICATOR_ALPHA),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * What the rail pads itself by: the system bars and a camera cutout, on top, bottom and start. The
 * screens beside it consume the start side, so a cutout isn't left twice (once by each).
 */
val navigationRailWindowInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
