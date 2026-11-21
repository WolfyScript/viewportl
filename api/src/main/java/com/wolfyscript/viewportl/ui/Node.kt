package com.wolfyscript.viewportl.ui

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.ui.layout.NodeArranger
import com.wolfyscript.viewportl.ui.modifier.ModifierStack
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.viewportl

/**
 * A Node in the Compose Tree Graph.
 *
 * ### Gap Buffer
 * Compose uses a type of gap-buffer to store the tree of Nodes.
 *
 * The buffers operations to insert, move, and remove nodes are handled by
 * - [insertChildAt],
 * - [removeChildrenAt],
 * - [moveChildren],
 * - and [clearChildren]
 *
 */
interface Node {

    companion object {
        val Constructor: () -> Node = { LayoutNode() }

        /**
         * Sets the [modifier stack][ModifierStackBuilder] on this [Node].
         *
         * Assigns the given modifier stack builder as the node's active modifiers,
         * replacing any previously configured modifier stack.
         *
         */
        val SetModifier: Node.(ModifierStackBuilder) -> Unit = { this.modifiers = it }

        /**
         * Sets the [com.wolfyscript.viewportl.ui.measurement.MeasurePolicy] on this [Node], defining how the node measures and sizes its content
         * within the layout system.
         *
         * The provided policy determines how child nodes are measured and laid out by this node,
         * including their intrinsic dimensions.
         */
        val SetMeasurePolicy: Node.(TypedMeasurePolicy<*>) -> Unit = { this.measurePolicy = it }
    }

    var parent: Node?
    var measurePolicy: MeasurePolicy

    /**
     * The builder responsible for constructing the [modifierStack] applied to this node.
     *
     * Modifiers collected through this builder influence how the node is measured,
     * arranged, and how its scope data is propagated. The resulting stack is
     * consumed by [arranger] during layout passes.
     */
    var modifiers: ModifierStackBuilder

    val arranger: NodeArranger

    /**
     * The stack of [ModifierNode]s that modify how this [Node] is measured and laid out.
     *
     * Used by the [NodeArranger] to apply accumulated modifications during
     * the measure, layout, and intrinsic sizing phases.
     */
    val modifierStack: ModifierStack

    fun insertChildAt(index: Int, child: Node)

    /**
     * Removes the section of child [Nodes][Node] from this Node.
     */
    fun removeChildrenAt(index: Int, count: Int)

    fun moveChildren(from: Int, to: Int, count: Int)

    fun clearChildren()

    fun forEachChild(action: (Node) -> Unit)

}