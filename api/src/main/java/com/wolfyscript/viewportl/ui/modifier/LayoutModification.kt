package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset

/**
 * Result of a [LayoutModifierNode] that consists of the modified [constraints]
 * and the function to produce the outgoing [measure] modification.
 */
interface LayoutModification {

    /**
     * The modified [Constraints]
     */
    val constraints: Constraints

    /**
     * The function to produce the [MeasureModification] based on information from the layout modification step (that produced [this][LayoutModification]), plus the
     * child [MeasureModification], which might come from another [LayoutModifierNode] or the [Node][com.wolfyscript.viewportl.ui.Node] itself.
     */
    val measure: MeasureModifyScope.(childMeasurements: MeasureModification) -> MeasureModification

}

/**
 * Result of a [LayoutModifierNode] on its way up modifying the [Measurements][com.wolfyscript.viewportl.ui.layout.Measurements] of a [Node][com.wolfyscript.viewportl.ui.Node]
 * using the [LayoutModification] produced in the pass down.
 */
interface MeasureModification {

    /**
     * The width of this **[LayoutModifierNode]**
     */
    val measuredWidth: Dp

    /**
     * The height of this **[LayoutModifierNode]**
     */
    val measuredHeight: Dp

    val width: Dp

    val height: Dp

    /**
     * The position relative to the previous Nodes origin
     */
    val position: Offset

    /**
     * Each Node and Modifier has an apparent and real coordinate system.
     * This value converts positions in the apparent coordinate system (dimensions visible to the parent) to the centred real coordinate system (inset position and dimensions).
     *
     * e.g. PaddingModifier has a real coordinate system positioned at (start, top) within the apparent coordinate system.
     */
    val apparentToRealCoordinateSystemOffset: Offset

    /**
     * The offset that this modifier applies to the placement of its node's children.
     *
     * Unlike [position], which shifts the modifier's own coordinate system (and therefore the
     * node as seen by its parent), [placementOffset] shifts where the node places its children
     * within its own coordinate space. It is accumulated over the whole modifier stack
     * (see [ModifierStack.contentPlacementOffset]) and seeds the placement scope of the node
     * (see `NodeArrangerImpl.afterPlace`).
     *
     * e.g. a scroll modifier reports `-scrollOffset` here, so children are placed shifted
     * against the viewport while the node itself (background, scrollbar) stays in place.
     */
    val placementOffset: Offset

    /**
     * An optional clip rectangle that this modifier declares for its node's subtree, in this
     * modifier's own coordinate space (see [DrawBounds]).
     *
     * The draw-preparation pass resolves it to viewport space (see `prepareDrawTree`) and
     * caches it on the node's [com.wolfyscript.viewportl.ui.layout.NodeArranger.clipBounds],
     * so drawing and hit-testing can skip content outside the clip.
     *
     * e.g. a scroll modifier clips its content to the viewport rectangle.
     */
    val clip: DrawBounds?

}
