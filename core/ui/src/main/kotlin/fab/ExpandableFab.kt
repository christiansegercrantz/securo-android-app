package com.usesecuro.core.ui.fab

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.Stable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import com.usesecuro.core.designsystem.component.isWideWindow
import com.usesecuro.core.designsystem.component.SecuroExtendedFab
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.usesecuro.core.designsystem.theme.dims
import com.usesecuro.core.ui.R

/** One action of an [ExpandableFab]. */
@Immutable
data class FabAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * Whether an [ExpandableFab] is open, and where its button and actions are, so a tap anywhere else
 * can close it ([closesFabMenuOnOutsideTap], [closesOpenFabMenuOnOutsideTap]).
 */
@Stable
class ExpandableFabState internal constructor(initiallyExpanded: Boolean) {
    var expanded by mutableStateOf(initiallyExpanded)

    /**
     * The button and each action, as last laid out; read only on a tap. Only these keep a tap: the
     * gaps between the actions and the empty space beside the shorter ones close the menu like the
     * rest of the screen.
     */
    internal val targets = mutableMapOf<Any, LayoutCoordinates>()
    internal var screen: LayoutCoordinates? = null

    internal companion object {
        val Saver: Saver<ExpandableFabState, Boolean> = Saver(
            save = { it.expanded },
            restore = { ExpandableFabState(it) },
        )
    }
}

/** An [ExpandableFabState], closed at first and kept across configuration changes. */
@Composable
fun rememberExpandableFabState(): ExpandableFabState =
    rememberSaveable(saver = ExpandableFabState.Saver) { ExpandableFabState(initiallyExpanded = false) }

/**
 * The FAB menu open anywhere in the window, so the app can close it on a tap outside the screen
 * that holds it (the floating section bar, the system bar's edge): see [closesOpenFabMenuOnOutsideTap].
 */
@Stable
class OpenFabMenu {
    internal var state: ExpandableFabState? by mutableStateOf(null)
    internal var window: LayoutCoordinates? = null
}

/** The window's [OpenFabMenu]; `null` outside the app shell (previews, screenshot tests). */
val LocalOpenFabMenu = staticCompositionLocalOf<OpenFabMenu?> { null }

/**
 * Closes whichever FAB menu is open when the window is touched anywhere outside it (put it on the
 * app's root, around the screens and the floating bar): the touch only closes the menu, it doesn't
 * reach what's under it, so a tap on the bar or on a row never does two things at once.
 */
fun Modifier.closesOpenFabMenuOnOutsideTap(open: OpenFabMenu): Modifier =
    this
        .onGloballyPositioned { open.window = it }
        .closesMenuOnOutsideTap(open, { open.state }, { open.window })

/**
 * Closes [state]'s open menu when the screen is touched anywhere outside it (put it on the
 * screen's `Scaffold`): the touch only closes the menu, it doesn't reach what's under it.
 * In the app, [closesOpenFabMenuOnOutsideTap] already covers the whole window; this keeps a screen
 * shown on its own (a preview, a test) working the same way.
 */
fun Modifier.closesFabMenuOnOutsideTap(state: ExpandableFabState): Modifier =
    this
        .onGloballyPositioned { state.screen = it }
        .closesMenuOnOutsideTap(state, { state }, { state.screen })

private fun Modifier.closesMenuOnOutsideTap(
    key: Any,
    state: () -> ExpandableFabState?,
    area: () -> LayoutCoordinates?,
): Modifier = pointerInput(key) {
    awaitEachGesture {
        // Seen before the screen's own handlers (the initial pass), so it can keep the touch.
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val open = state()?.takeIf { it.expanded }
        val where = area()?.takeIf { it.isAttached }?.localToRoot(down.position)
        if (open != null && where != null && !open.isInMenu(where)) {
            down.consume()
            open.expanded = false
            // The rest of that touch (moves, the release) is consumed too.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** Whether [rootPosition], in the window, falls on the open menu's button or one of its actions. */
private fun ExpandableFabState.isInMenu(rootPosition: Offset): Boolean =
    targets.values.any { it.isAttached && it.boundsInRoot().contains(rootPosition) }

/**
 * Material 3's FAB menu (`FloatingActionButtonMenu`): an "add" toggle button that morphs into
 * "close" and opens [actions] above it, each with its label. Choosing one, Back, or (with
 * [closesFabMenuOnOutsideTap] on the screen, sharing [state]) a tap outside it closes it.
 * Like the other FABs, the button shrinks into its corner when [visible] turns false (see
 * `FabScrollVisibility`); an open menu keeps it.
 *
 * A menu of one action is no menu: that action is the button itself, an extended FAB with its
 * icon and label ("Add account"), one tap instead of two and nothing hidden behind a "+".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpandableFab(
    actions: List<FabAction>,
    modifier: Modifier = Modifier,
    state: ExpandableFabState = rememberExpandableFabState(),
    visible: Boolean = true,
) {
    actions.singleOrNull()?.let { only ->
        SecuroExtendedFab(
            onClick = only.onClick,
            text = only.label,
            modifier = modifier,
            visible = visible,
            icon = { Icon(only.icon, contentDescription = null) },
        )
        return
    }
    var expanded by state::expanded
    BackHandler(enabled = expanded) { expanded = false }
    // The app closes it on a tap anywhere in the window while it's open.
    val openMenu = LocalOpenFabMenu.current
    if (openMenu != null) {
        DisposableEffect(openMenu, state, expanded) {
            if (expanded) openMenu.state = state
            onDispose { if (openMenu.state === state) openMenu.state = null }
        }
    }
    val openLabel = stringResource(R.string.core_ui_fab_open)
    val closeLabel = stringResource(R.string.core_ui_fab_close)
    // The menu pads its button by 16 dp at the side and below (Material's FabMenuPaddingHorizontal and
    // FabMenuButtonPaddingBottom), on top of the Scaffold's own FAB margin: shifted back, the "+" sits
    // where a single FAB does (offset follows the layout direction, so it holds right to left too).
    val inset = MaterialTheme.dims.spacing.l
    // Material's medium size on wide windows, like the other FABs (SecuroExtendedFab).
    val wide = isWideWindow()
    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier
            .offset(x = inset, y = inset),
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { expanded = it },
                modifier = Modifier
                    .onGloballyPositioned { state.targets[BUTTON] = it }
                    .animateFloatingActionButton(visible || expanded, Alignment.BottomEnd)
                    .semantics {
                    contentDescription = if (expanded) closeLabel else openLabel
                },
                containerSize = if (wide) {
                    ToggleFloatingActionButtonDefaults.containerSizeMedium()
                } else {
                    ToggleFloatingActionButtonDefaults.containerSize()
                },
                containerCornerRadius = if (wide) {
                    ToggleFloatingActionButtonDefaults.containerCornerRadiusMedium()
                } else {
                    ToggleFloatingActionButtonDefaults.containerCornerRadius()
                },
            ) {
                val icon by remember { derivedStateOf { if (checkedProgress > HALFWAY) Icons.Rounded.Close else Icons.Rounded.Add } }
                Icon(
                    painter = rememberVectorPainter(icon),
                    contentDescription = null,
                    // The default icon size: the medium one drew nothing on the Galaxy Tab (1.5.0-rc01).
                    modifier = Modifier.animateIcon({ checkedProgress }),
                )
            }
        },
    ) {
        actions.forEachIndexed { index, action ->
            FloatingActionButtonMenuItem(
                modifier = Modifier.onGloballyPositioned { state.targets[index] = it },
                onClick = {
                    expanded = false
                    action.onClick()
                },
                icon = { Icon(action.icon, contentDescription = null) },
                text = { Text(action.label) },
            )
        }
    }
}

/** The key of the menu's button among its tap targets (the actions are keyed by their index). */
private const val BUTTON = "button"

/** The icon swaps halfway through the morph. */
private const val HALFWAY = 0.5f
