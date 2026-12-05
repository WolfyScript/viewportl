package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.NodeValueSyncHolder
import com.wolfyscript.viewportl.ui.layout.NodeArranger
import com.wolfyscript.viewportl.ui.measurement.TypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.ModifierStack
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder

/**
 * A node in a layout tree, representing a single element that participates in
 * measurement, arrangement, and modifier application.
 *
 * Each node maintains a parent-child relationship, holds [modifiers] that
 * influence its layout behaviour, and delegate measurement and arrangement
 * to their [measurePolicy] and [arranger] respectively.
 *
 * The concrete implementation is [LayoutNode], created via the
 * [Constructor] factory in the companion object.
 */
interface Node {

    companion object {
        /**
         * Factory function that creates a new [Node] instance for the layout tree.
         *
         * Invoking this function produces a fresh [LayoutNode] with default configuration,
         * suitable for insertion into the compose graph via [insertChildAt].
         */
        val Constructor: (ComposedView) -> Node = { LayoutNode(it, valueSyncHolder = NodeValueSyncHolder()) }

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

    /**
     * The parent [Node] in the node tree hierarchy.
     *
     * Represents the direct parent of this node. Will be `null` if this node is a root node
     * with no parent in the tree. Used to navigate upward in the node hierarchy
     * and to manage the parent-child relationship when children are inserted, moved, or removed.
     */
    var parent: Node?

    /**
     * The builder responsible for constructing the [modifierStack] applied to this node.
     *
     * Modifiers collected through this builder influence how the node is measured,
     * arranged, and how its scope data is propagated. The resulting stack is
     * consumed by [arranger] during layout passes.
     */
    var modifiers: ModifierStackBuilder

    /**
     * The policy that defines how this node measures its children and computes
     * its own intrinsic dimensions.
     *
     * During the layout pass, this node delegates its measurement to this
     * [com.wolfyscript.viewportl.ui.measurement.MeasurePolicy], which receives the list of measurable children and the
     * constraints imposed by the parent. The policy returns the resulting
     * [com.wolfyscript.viewportl.ui.layout.Measurements] for the node.
     *
     * The policy also determines intrinsic size behaviour (minimum and maximum
     * intrinsic width and height) used by parent layouts that request intrinsic
     * measurements from this node.
     */
    var measurePolicy: TypedMeasurePolicy<*>

    /**
     * The [NodeArranger] responsible for measuring and placing this [Node] within its parent's layout.
     * Delegates the arrangement (size determination and position assignment) of this node to the arranger,
     * which applies any measure and layout modifications from the [modifierStack] before computing
     * the final size and offset.
     */
    val arranger: NodeArranger

    /**
     * The stack of [ModifierNode]s that modify how this [Node] is measured and laid out.
     *
     * Used by the [NodeArranger] to apply accumulated modifications during
     * the measure, layout, and intrinsic sizing phases.
     */
    val modifierStack: ModifierStack

    /**
     * Inserts the given child node at the specified position in this node's child list.
     *
     * @param index The position at which the child should be inserted. Must be between 0 and the current number of children (inclusive).
     * @param child The node to insert as a child of this node.
     */
    fun insertChildAt(index: Int, child: Node)

    /**
     * Removes the specified number of child nodes starting from the given index in this node's child list.
     *
     * @param index The position at which to start removing children. Must be a valid index within the current child list.
     * @param count The number of child nodes to remove starting from the specified index.
     */
    fun removeChildrenAt(index: Int, count: Int)

    /**
     * Moves a range of child nodes from one position to another within this node's child list, preserving their relative order.
     *
     * @param from The index at which to start selecting the children to move. Must be a valid index within the current child list.
     * @param to The index at which the moved children should be placed. Must be a valid index within the child list (inclusive of the size).
     * @param count The number of consecutive child nodes to move starting from the specified [from] index.
     */
    fun moveChildren(from: Int, to: Int, count: Int)

    /**
     * Removes all child nodes from this node's child list.
     *
     * After this call, the child list of this node will be empty.
     */
    fun clearChildren()

    /**
     * Iterates over all child nodes of this node, applying the given action to each child in order.
     *
     * @param action The lambda to be invoked for each child node of this node.
     */
    fun forEachChild(action: (Node) -> Unit)

}