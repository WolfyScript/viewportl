package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReusableComposeNode
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.ModelNodeApplier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.Node.Companion.SetMeasurePolicy
import com.wolfyscript.viewportl.ui.Node.Companion.SetModifier
import com.wolfyscript.viewportl.ui.measurement.TypedMeasurePolicy

/**
 * Creates a layout node that arranges its children according to the provided [MeasurePolicy].
 *
 * The layout is implemented as a reusable compose node. On composition, it registers
 * the [measurePolicy] and [modifier] on the underlying node, and places [content]
 * inside it. The children are measured and positioned by the supplied measure policy.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack
 *        applied to this layout node.
 * @param content The composable lambda that produces the children of this layout.
 * @param measurePolicy The [MeasurePolicy] that defines how to measure the children
 *        and calculate the final layout dimensions.
 */
@Composable
fun Layout(modifier: ModifierStackBuilder, content: @Composable () -> Unit, measurePolicy: TypedMeasurePolicy<*>) {
    ReusableComposeNode<Node, ModelNodeApplier>(
        factory = Node.Constructor,
        update = {
            set(measurePolicy, SetMeasurePolicy)
            set(modifier, SetModifier)
        },
        content = content
    )
}