package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.ModifierTypes
import com.wolfyscript.viewportl.ui.modifier.ScrollModifier
import com.wolfyscript.viewportl.ui.modifier.ScrollModifierDataImpl
import com.wolfyscript.viewportl.ui.modifier.createTypedModifier

/**
 * A scrollable area that replaces the Minecraft `AbstractScrollArea`/`ScrollableLayout`
 * widgets: its content is measured with an unbounded main axis and scrolled against the
 * viewport via the mouse wheel.
 *
 * The content is arranged like a [Box]. Wrap it in a [Column]/[Row] to lay out multiple children.
 * Content larger than the viewport is clipped and a scrollbar is drawn at the viewport's edge.
 *
 * The scroll modifier is applied as the outermost modifier of the node, so the node's outer
 * size is the viewport (the incoming constraints coerced) and any background texture passed
 * via [modifier] covers the viewport. Size/fill modifiers in [modifier] constrain the
 * *content* instead — to give the scroll area fixed bounds, wrap it, e.g.
 * `Box(Modifier.height(100.dp)) { ScrollArea { ... } }`.
 *
 * @param modifier the modifier stack builder applied after the scroll modifier (background
 * texturing, padding of the content, …)
 * @param scrollRate how many layout units one scroll input step moves (defaults to
 * [ScrollAreaDefaults.ScrollRate])
 * @param vertical whether the vertical axis is scrollable
 * @param horizontal whether the horizontal axis is scrollable
 * @param content the composable lambda that produces the scrollable content
 */
@Composable
fun ScrollArea(
    modifier: ModifierStackBuilder = Modifier,
    scrollRate: Int = ScrollAreaDefaults.ScrollRate,
    vertical: Boolean = true,
    horizontal: Boolean = false,
    content: @Composable () -> Unit,
) {
    // The scroll offsets are owned by the composition: remembered snapshot state that the
    // server writes on scroll input and syncs to clients (see ScrollModifierNode.scrollBy).
    // Remembering the data keeps the sync slot uuids stable across recompositions.
    val verticalState = remember { mutableFloatStateOf(0f) }
    val horizontalState = remember { mutableFloatStateOf(0f) }

    val data = remember(vertical, horizontal, scrollRate) {
        ScrollModifierDataImpl(
            verticalOffset = SyncSlot.local(ValueTypes.FLOAT, SourceValueProvider { verticalState.floatValue }),
            horizontalOffset = SyncSlot.local(ValueTypes.FLOAT, SourceValueProvider { horizontalState.floatValue }),
            onVerticalOffsetChange = { verticalState.value = it },
            onHorizontalOffsetChange = { horizontalState.value = it },
            scrollRate = scrollRate,
            vertical = vertical,
            horizontal = horizontal,
        )
    }

    // The scroll modifier goes first (outermost): the node reports the viewport as its outer
    // size, background textures resolve to the viewport and user modifiers (padding etc.)
    // apply inside the viewport.
    val stack = Modifier
    stack.push(ModifierTypes.scroll.resolveOrThrow().createTypedModifier(data))
    for (mod in modifier.data) {
        stack.push(mod)
    }

    Layout(
        stack,
        content = content,
        MeasurePolicies.box.resolveOrThrow()
            .createTypedMeasurePolicy(BoxMeasurePolicy()),
    )
}

/**
 * Defaults of the [ScrollArea], mirroring the Minecraft `AbstractScrollArea.ScrollbarSettings`
 * constants.
 */
object ScrollAreaDefaults {

    /** How many layout units one scroll input step moves (MC's `ScrollableLayout` uses 10). */
    const val ScrollRate: Int = 10

    /** The width of the scrollbar in layout units (MC: 6). */
    const val ScrollbarWidth: Int = 6

    /** The minimum height (width, horizontal) of the scrollbar thumb in layout units (MC: 32). */
    const val ScrollbarMinHeight: Int = 32

}