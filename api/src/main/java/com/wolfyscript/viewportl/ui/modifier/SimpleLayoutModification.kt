package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.layout.Dp

class SimpleLayoutModification(
    override val constraints: Constraints,
    override val measure: MeasureModifyScope.(MeasureModification) -> MeasureModification,
) : LayoutModification

class SimpleMeasureModification(
    override val measuredWidth: Dp,
    override val measuredHeight: Dp,
    override val width: Dp = measuredWidth,
    override val height: Dp = measuredHeight,
    override val position: Offset = Offset.Zero,
    override val apparentToRealCoordinateSystemOffset: Offset = Offset.Zero,
    override val placementOffset: Offset = Offset.Zero,
    override val clip: DrawBounds? = null,
) : MeasureModification