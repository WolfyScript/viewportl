package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset

/**
 * Scope in which the incoming [Constraints] are modified.
 *
 * The modifications are ran top-down, so that the [com.wolfyscript.viewportl.ui.Node] receives the
 * [LayoutModification] after the last modifier.
 */
interface LayoutModifyScope {

    /**
     * Resolves the minimum intrinsic width of the node's content for the given cross-axis [height].
     *
     * This is the smallest width the content can occupy while still being rendered correctly
     * at the given [height].
     *
     * @param height the cross-axis size (height) the width is resolved for
     * @return the minimum intrinsic width for the given [height]
     */
    fun minIntrinsicWidth(height: Dp): Dp

    /**
     * Resolves the minimum intrinsic height of the node's content for the given cross-axis [width].
     *
     * This is the smallest height the content can occupy while still being rendered correctly
     * at the given [width].
     *
     * @param width the cross-axis size (width) the height is resolved for
     * @return the minimum intrinsic height for the given [width]
     */
    fun minIntrinsicHeight(width: Dp): Dp

    /**
     * Resolves the maximum intrinsic width of the node's content for the given cross-axis [height].
     *
     * This is the width at which increasing the height further no longer decreases the minimum
     * intrinsic height of the content.
     *
     * @param height the cross-axis size (height) the width is resolved for
     * @return the maximum intrinsic width for the given [height]
     */
    fun maxIntrinsicWidth(height: Dp): Dp

    /**
     * Resolves the maximum intrinsic height of the node's content for the given cross-axis [width].
     *
     * This is the height at which increasing the width further no longer decreases the minimum
     * intrinsic width of the content.
     *
     * @param width the cross-axis size (width) the height is resolved for
     * @return the maximum intrinsic height for the given [width]
     */
    fun maxIntrinsicHeight(width: Dp): Dp

    fun modifyLayout(
        modifiedConstraints: Constraints,
        measure: MeasureModifyScope.(childMeasure: MeasureModification) -> MeasureModification,
    ): LayoutModification

}

/**
 * Scope in which the outgoing layout is modified using the previously calculated [LayoutModification]s.
 *
 * The [LayoutModification]s are ran in reverse order (bottom up), so that the
 * [com.wolfyscript.viewportl.ui.Node]s' [com.wolfyscript.viewportl.ui.layout.Measurements] are calculated first and then passed up the modifier stack.
 */
interface MeasureModifyScope {

    /**
     * Produces the [MeasureModification] of this modifier step.
     *
     * @param measuredWidth the width reported for this modifier's coordinate system
     * @param measuredHeight the height reported for this modifier's coordinate system
     * @param offset the position offset of this modifier's coordinate system relative to the
     *        inner coordinate system (e.g. the inset of a padding modifier)
     * @param placementOffset the offset applied to the placement of the node's children
     *        (see [MeasureModification.placementOffset]), e.g. the negative scroll offset
     * @param clip an optional clip rectangle for the node's subtree in this modifier's
     *        coordinate space (see [MeasureModification.clip])
     */
    fun modifyMeasure(
        measuredWidth: Dp,
        measuredHeight: Dp,
        offset: Offset,
        placementOffset: Offset = Offset.Zero,
        clip: DrawBounds? = null,
    ): MeasureModification

}

/**
 * Scope in which the incoming cross axis size (width/height) for child intrinsics is modified.
 *
 * These modifications are ran top down, so that
 *
 */
interface IntrinsicModifyIncomingScope {

    fun childIntrinsicMinWidth(height: Dp): Dp

    fun childIntrinsicMinHeight(width: Dp): Dp

    fun childIntrinsicMaxWidth(height: Dp): Dp

    fun childIntrinsicMaxHeight(width: Dp): Dp

}
