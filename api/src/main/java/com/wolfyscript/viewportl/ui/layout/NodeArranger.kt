package com.wolfyscript.viewportl.ui.layout

import com.wolfyscript.viewportl.ui.LayoutCoordinates
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.modifier.DrawBounds

/**
 * The component responsible for measuring and placing a [Node] within its parent's layout.
 *
 * A `NodeArranger` wraps a specific [Node] and mediates all layout-related operations
 * performed on that node by its parent. It combines the node's inherent [measurePolicy]
 * with any modifications contributed by the node's [modifierStack][Node.modifierStack],
 * producing the final measured size and arranged layout for the node.
 *
 * As a [Measurable], it exposes the node's dimensions to its parent via [measure].
 * As a [Placeable], it reports its resolved width and height and supports offset
 * assignment through [placeNoOffset].
 */
interface NodeArranger : Measurable, Placeable {

    /**
     * The [Node] that this arranger is responsible for measuring and placing within its parent's layout.
     *
     * This is the node whose dimensions are resolved and whose internal content is arranged
     * by this [NodeArranger]. All layout-related operations performed by the parent are
     * delegated to this arranger through the wrapped node.
     */
    val node: Node

    /**
     * The outer position of the [node] in the parent [Node]
     */
    val outerPosition: Offset

    /**
     * The inner coordinate system of the [node] itself. This coordinate system is visible and linked to child [NodeArranger.outerCoordinateSystem]s.
     * It may equal the [outerCoordinateSystem] if no layout modifiers are applied.
     */
    val innerCoordinateSystem: LayoutCoordinates

    /**
     * The outer coordinate system of the [node], linked to and placed in the parent [Node]s inner coordinate system.
     */
    val outerCoordinateSystem: LayoutCoordinates

    /**
     * The position of this node's inner coordinate system in the root's viewport space,
     * as cached by the draw-preparation pass (see `prepareDrawTree`) after layout.
     *
     * This is `Offset.Zero` until the first draw-preparation pass has run for this node.
     */
    val absoluteOffset: Offset

    /**
     * The clip rectangle that a modifier of this node declares for its subtree,
     * resolved to viewport space by the [draw-preparation pass][com.wolfyscript.viewportl.ui.prepareDrawTree].
     *
     * This is `null` until the first draw-preparation pass has run for this node, or when no
     * modifier of this node declares a clip. Drawing and hit-testing intersect it with the
     * clips inherited from ancestor nodes to skip content outside the visible area.
     */
    val clipBounds: DrawBounds?

    /**
     * Remeasures the [Node] based on the given [constraints] (if they are different from the previous constraints).
     *
     * @return whether the size of the node has changed or not. true if it has; false otherwise
     */
    fun remeasure(constraints: Constraints): Boolean

    fun layout()

}