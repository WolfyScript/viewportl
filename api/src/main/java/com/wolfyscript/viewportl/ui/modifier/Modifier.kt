package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.IntrinsicDimension
import com.wolfyscript.viewportl.ui.IntrinsicSize
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SimpleModifierStackBuilder
import com.wolfyscript.viewportl.ui.layout.Dp

/**
 * A data holder that encapsulates the values needed to create or update a [ModifierNode].
 *
 * Implementations of this interface carry the modifier-specific data and
 * are responsible for instantiating a new [N] via [create] or
 * applying the stored values to an existing node via [update].
 *
 * @param N The concrete [ModifierNode] type produced and consumed by this data holder.
 */
interface ModifierData<N : ModifierNode> {

    /**
     * Creates a new instance of the concrete [N] [ModifierNode] using the data held by this instance.
     *
     * @return A newly instantiated [ModifierNode] of type [N] populated with the stored modifier values.
     */
    fun create(layoutNode: LayoutNode): N {
        return layoutNode.view.backend.modifierFactory.create(this, layoutNode)
    }

    /**
     * Applies the modifier values stored in this data holder to an existing [ModifierNode] instance.
     *
     * @param node The existing [ModifierNode] of type [N] to which the stored modifier values will be applied.
     */
    fun update(node: N)

}

/**
 * The actual stateful Modifier used to modify the behaviour and appearance of a [com.wolfyscript.viewportl.ui.Node]
 */
interface ModifierNode {

    fun onAttach() {}

    fun onDetach() {}

    fun onMeasurementsChanged() {}

    fun onLayoutChanged() {}

}

abstract class LifecycleAwareModifierNode : ModifierNode {

    val layoutNode: LayoutNode
        get() = node ?: throw NoSuchElementException("Failed to get layout node for $this: layoutNode not set; layout node can only be accessed after detach!")
    val view: View
        get() = layoutNode.view

    private var node: LayoutNode? = null

    internal fun attach(layoutNode: LayoutNode) {
        this.node = layoutNode
        onAttach()
    }

    internal fun detach() {
        node = null
        onDetach()
    }

}

fun interface IntrinsicMeasureBlock {

    operator fun invoke(
        dimension: IntrinsicDimension,
        intrinsicSize: IntrinsicSize,
        crossAxisSize: Dp,
    ): Dp
}

val Modifier
    get() = SimpleModifierStackBuilder()
