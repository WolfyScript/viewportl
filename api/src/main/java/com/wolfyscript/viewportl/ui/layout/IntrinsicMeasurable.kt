package com.wolfyscript.viewportl.ui.layout

import com.wolfyscript.viewportl.ui.IntrinsicSize

/**
 * Interface that exposes intrinsic size information for a layout element.
 *
 * Implementations provide the minimum and maximum dimensions an element can occupy
 * along each axis for a given size on the perpendicular axis. Layout containers
 * use these values to perform intrinsic sizing when a child's size is not explicitly
 * specified. The `scopeData` property may carry additional context needed by the
 * implementing element during intrinsic measurement.
 */
interface IntrinsicMeasurable {

    val scopeData: Any?

    /**
     * Returns the minimum intrinsic width of this element for the given height.
     *
     * This method allows a layout container to determine the smallest width this element
     * can occupy when constrained to the specified cross-axis height.
     *
     * @param height The cross-axis size (in dp) at which the minimum width is computed.
     * @return The minimum intrinsic width (in dp) of this element for the given height.
     */
    fun minIntrinsicWidth(height: Dp): Dp

    /**
     * Returns the maximum intrinsic width of this element for the given height.
     *
     * This method allows a layout container to determine the largest width this element
     * can occupy when constrained to the specified cross-axis height.
     *
     * @param height The cross-axis size (in dp) at which the maximum width is computed.
     * @return The maximum intrinsic width (in dp) of this element for the given height.
     */
    fun maxIntrinsicWidth(height: Dp): Dp

    /**
     * Returns the minimum intrinsic height of this element for the given width.
     *
     * This method allows a layout container to determine the smallest height this element
     * can occupy when constrained to the specified cross-axis width.
     *
     * @param width The cross-axis size (in dp) at which the minimum height is computed.
     * @return The minimum intrinsic height (in dp) of this element for the given width.
     */
    fun minIntrinsicHeight(width: Dp): Dp

    /**
     * Returns the maximum intrinsic height of this element for the given width.
     *
     * This method allows a layout container to determine the largest height this element
     * can occupy when constrained to the specified cross-axis width.
     *
     * @param width The cross-axis size (in dp) at which the maximum height is computed.
     * @return The maximum intrinsic height (in dp) of this element for the given width.
     */
    fun maxIntrinsicHeight(width: Dp): Dp

    /**
     * Resolves the intrinsic size along the main axis for the given layout orientation and cross-axis constraint.
     *
     * For a horizontal layout, the main axis is width.
     * For a vertical layout, the main axis is height.
     *
     * @param orientation The layout orientation that determines which dimension is the main axis.
     * @param mainAxisSize Whether to resolve the minimum or maximum intrinsic size along the main axis.
     * @param crossAxisSize The cross-axis size (in dp) constraining the main-axis intrinsic measurement.
     * @return The resolved intrinsic size (in dp) along the main axis for the given orientation and constraint.
     */
    fun mainAxisIntrinsicSize(orientation: LayoutOrientation, mainAxisSize: IntrinsicSize, crossAxisSize: Dp): Dp {
        return when (orientation) {
            LayoutOrientation.Horizontal -> if (mainAxisSize == IntrinsicSize.Min) {
                minIntrinsicWidth(crossAxisSize)
            } else {
                maxIntrinsicWidth(crossAxisSize)
            }

            LayoutOrientation.Vertical -> if (mainAxisSize == IntrinsicSize.Min) {
                minIntrinsicHeight(crossAxisSize)
            } else {

                maxIntrinsicHeight(crossAxisSize)
            }
        }
    }

    /**
     * Resolves the intrinsic size along the cross axis for the given layout orientation and cross-axis constraint.
     *
     * For a horizontal layout, the cross axis is height.
     * For a vertical layout, the cross axis is width.
     *
     * @param orientation The layout orientation that determines which dimension is the cross axis.
     * @param crossAxisSize Whether to resolve the minimum or maximum intrinsic size along the cross axis.
     * @param mainAxisSize The main-axis size (in dp) constraining the cross-axis intrinsic measurement.
     * @return The resolved intrinsic size (in dp) along the cross axis for the given orientation and constraint.
     */
    fun crossAxisIntrinsicSize(orientation: LayoutOrientation, crossAxisSize: IntrinsicSize, mainAxisSize: Dp): Dp {
        return when (orientation) {
            LayoutOrientation.Horizontal -> if (crossAxisSize == IntrinsicSize.Min) {
                minIntrinsicHeight(mainAxisSize)
            } else {
                maxIntrinsicHeight(mainAxisSize)
            }

            LayoutOrientation.Vertical -> if (crossAxisSize == IntrinsicSize.Min) {
                minIntrinsicWidth(mainAxisSize)
            } else {
                maxIntrinsicWidth(mainAxisSize)
            }
        }
    }

}