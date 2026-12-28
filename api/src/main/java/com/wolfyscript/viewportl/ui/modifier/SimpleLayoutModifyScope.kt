package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.coerceIn

class SimpleLayoutModifyScope(
    private val intrinsicScope: IntrinsicModifyIncomingScope,
) : LayoutModifyScope {

    override fun minIntrinsicWidth(height: Dp): Dp = intrinsicScope.childIntrinsicMinWidth(height)

    override fun minIntrinsicHeight(width: Dp): Dp = intrinsicScope.childIntrinsicMinHeight(width)

    override fun maxIntrinsicWidth(height: Dp): Dp = intrinsicScope.childIntrinsicMaxWidth(height)

    override fun maxIntrinsicHeight(width: Dp): Dp = intrinsicScope.childIntrinsicMaxHeight(width)

    override fun modifyLayout(
        modifiedConstraints: Constraints,
        measure: MeasureModifyScope.(MeasureModification) -> MeasureModification,
    ): LayoutModification {
        return SimpleLayoutModification(modifiedConstraints, measure)
    }

}

class SimpleMeasureModifyScope(val incomingConstraints: Constraints) : MeasureModifyScope {

    override fun modifyMeasure(
        measuredWidth: Dp,
        measuredHeight: Dp,
        offset: Offset,
        placementOffset: Offset,
        clip: DrawBounds?,
    ): MeasureModification {
        // Make sure the defined width is within the constraints & center it if is smaller
        val width = measuredWidth.coerceIn(incomingConstraints.minWidth, incomingConstraints.maxWidth)
        val height = measuredHeight.coerceIn(incomingConstraints.minHeight, incomingConstraints.maxHeight)

        val apparentToRealOffset = Offset((width - measuredWidth) / 2, (height - measuredHeight) / 2)
        return SimpleMeasureModification(
            measuredWidth,
            measuredHeight,
            width,
            height,
            position = offset,
            apparentToRealCoordinateSystemOffset = apparentToRealOffset,
            placementOffset = placementOffset,
            clip = clip,
        )
    }

}