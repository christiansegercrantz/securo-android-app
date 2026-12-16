package com.usesecuro.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.usesecuro.core.designsystem.theme.dims
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import com.usesecuro.core.designsystem.theme.LocalDims

/**
 * The system navigation bar's height under the floating bar, while it shows: [FloatingNavBarHost]
 * takes that inset away from the screens (so their content runs to the bottom edge, behind the
 * gesture bar, edge to edge) and gives it back here, for what must stay clear of the floating bar.
 * Zero elsewhere (no floating bar, previews, screenshot tests).
 */
val LocalFloatingNavBarInset = compositionLocalOf { 0.dp }

/**
 * The room a list leaves at its end for the floating bar: the bar with its margins and the system
 * navigation bar under it. Lists put it in their content padding, so they still scroll behind the
 * bar, down to the screen's bottom edge, and their last row still comes clear of it.
 */
@Composable
fun floatingNavBarClearance(): Dp =
    MaterialTheme.dims.layout.floatingNavBarClearance + LocalFloatingNavBarInset.current

/**
 * Lifts a section root's floating action button above the floating bar (and the system navigation
 * bar under it). Lists use [floatingNavBarClearance] in their content padding instead, so they
 * still scroll behind it.
 */
fun Modifier.floatingNavBarPadding(): Modifier = this then FloatingNavBarPaddingElement

private data object FloatingNavBarPaddingElement :
    ModifierNodeElement<FloatingNavBarPaddingNode>() {
    override fun create() = FloatingNavBarPaddingNode()

    override fun update(node: FloatingNavBarPaddingNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "floatingNavBarPadding"
    }
}

private class FloatingNavBarPaddingNode : Modifier.Node(), LayoutModifierNode,
    CompositionLocalConsumerModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val bottom = (currentValueOf(LocalDims).layout.floatingNavBarClearance +
            currentValueOf(LocalFloatingNavBarInset)).roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = -bottom))
        return layout(placeable.width, constraints.constrainHeight(placeable.height + bottom)) {
            placeable.place(0, 0)
        }
    }
}
