package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReusableComposeNode
import com.wolfyscript.viewportl.gui.model.LocalView
import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.NodeChangeTarget
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.ModelNodeApplier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.measurement.TypedMeasurePolicy

/**
 * Creates a layout node that arranges its children according to the provided [MeasurePolicy].
 *
 * The layout is implemented as a reusable compose node. On composition, it registers
 * the [measurePolicy] and [modifier] on the underlying node, and places [content]
 * inside it. The children are measured and positioned by the supplied measure policy.
 *
 * Whenever the [measurePolicy] or [modifier] of an existing node changes, the owning
 * view is notified via
 * [onNodeContentChanged][com.wolfyscript.viewportl.runtime.NodeChangeTarget.onNodeContentChanged],
 * if it supports it, allowing it to send an update payload to remote viewers.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack
 *        applied to this layout node.
 * @param content The composable lambda that produces the children of this layout.
 * @param measurePolicy The [MeasurePolicy] that defines how to measure the children
 *        and calculate the final layout dimensions.
 */
@Composable
fun Layout(modifier: ModifierStackBuilder, content: @Composable () -> Unit, measurePolicy: TypedMeasurePolicy<*>) {
    val view = LocalView.current
    ReusableComposeNode<Node, AbstractApplier<Node>>(
        factory = {
            Node.Constructor(view as ComposedView)
        },
        update = {
            // The blocks only run when the value actually changes (or on first
            // insertion), so onNodeContentChanged is a no-op for unchanged nodes
            // and for nodes that have not been sent yet (cache miss).
            set(measurePolicy) {
                this.measurePolicy = measurePolicy
                (view as? NodeChangeTarget)?.onNodeContentChanged(this as LayoutNode)
            }
            set(modifier) {
                this.modifiers = modifier
                (view as? NodeChangeTarget)?.onNodeContentChanged(this as LayoutNode)
            }
        },
        content = content
    )
}
