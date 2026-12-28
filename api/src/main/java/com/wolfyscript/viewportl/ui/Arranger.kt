package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.ui.layout.*
import com.wolfyscript.viewportl.ui.measurement.SimpleMeasureScope
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.IntrinsicMeasureBlock
import com.wolfyscript.viewportl.ui.modifier.ScopeDataModifierNode

internal class NodeArrangerImpl(override val node: LayoutNode) : NodeArranger {

    private val layoutDirection: LayoutDirection = LayoutDirection.LtR

    override var innerCoordinateSystem: LayoutCoordinates = LayoutCoordinates(null, Dp.Zero, Dp.Zero)
        private set

    override var outerCoordinateSystem: LayoutCoordinates = innerCoordinateSystem
        private set

    override var outerPosition: Offset = Offset.Zero
    override val width: Dp
        get() = outerCoordinateSystem.width
    override val height: Dp
        get() = outerCoordinateSystem.height

    private var sizeOffset: Offset = Offset.Zero

    override var absoluteOffset: Offset = Offset.Zero
        internal set

    override var clipBounds: DrawBounds? = null
        internal set

    /**
     * The inner measurements of the [LayoutNode]
     */
    internal var measurements: Measurements = Measurements()
        set(value) {
            val previous = field
            field = value

            if (previous != value) {
                onInnerMeasureChange()
            }
        }

    override val scopeData: Any?
        get() {
            var scopeData: Any? = null
            node.modifierStack.forEachOfType(ScopeDataModifierNode::class) {
                scopeData = it.modifyScopeData(scopeData)
            }
            return scopeData
        }
    val childMeasurables
        get() = buildList<Measurable> {
            node.forEachChild { child -> add(child.arranger) }
        }

    /**
     * The lastest incoming constraints used to measure the current [measurements].
     */
    private var incomingConstraints: Constraints = Constraints()

    private var requiresRemeasure = false
    private var requiresReplacement = false

    override fun measure(constraints: Constraints): Placeable {
        val modification = node.modifierStack.modifyMeasure(constraints, measureIntrinsics)
        return measureSelf(constraints) {
            val measureScope = SimpleMeasureScope(layoutDirection)
            with(node.measurePolicy.value) {
                measureScope.measure(childMeasurables, modification.constraints)
            }
        }
    }

    /**
     * Measures this Node's own dimensions based on the incoming [constraints] and the defined measure function [fn]
     */
    private fun measureSelf(constraints: Constraints, fn: () -> Measurements): Placeable {
        incomingConstraints = constraints
        measurements = fn()

        node.modifierStack.modifyLayout(innerCoordinateSystem)

        outerCoordinateSystem = node.modifierStack.outerCoordinateSystem ?: innerCoordinateSystem
        outerCoordinateSystem.parent = node.parent?.arranger?.innerCoordinateSystem

        return this
    }

    override fun placeNoOffset(
        x: Dp,
        y: Dp,
    ) {
        this.outerPosition = Offset(x, y)
        outerCoordinateSystem.position = outerPosition
        afterPlace()
    }

    private fun afterPlace() {
        measurements.placeChildren.let { place ->
            SimplePlacementScope().apply { offset = placementOffset }.place()
        }
        onLayoutChange()
    }

    /**
     * The offset that seeds the placement scope of this node's children: the (currently
     * unused) [sizeOffset] plus the children-placement offsets accumulated from the layout
     * modifiers of this node's stack (see [ModifierStackImpl.contentPlacementOffset]),
     * e.g. the negative scroll offset of a scroll modifier.
     */
    private val placementOffset: Offset
        get() = sizeOffset + node.modifierStack.contentPlacementOffset

    override fun remeasure(constraints: Constraints): Boolean {
        if (incomingConstraints != constraints) {
            incomingConstraints = constraints
            val previousMeasurements = measurements
            measure(constraints)
            return previousMeasurements != measurements
        }
        return false
    }

    override fun layout() {
        val scope = SimplePlacementScope()
        scope.offset = placementOffset
        measurements.placeChildren(scope)
    }

    fun onLayoutChange() {
        node.modifierStack.onLayoutChange()
    }

    fun onInnerMeasureChange() {
        // TODO: is this centering still needed?
//        width = outerCoordinateSystem.width // measurements.width.coerceIn(incomingConstraints.minWidth, incomingConstraints.maxWidth)
//        height = outerCoordinateSystem.height // measurements.height.coerceIn(incomingConstraints.minHeight, incomingConstraints.maxHeight)
//        sizeOffset = Offset((width - measurements.width) / 2, (height - measurements.height) / 2)

        innerCoordinateSystem.width = measurements.width
        innerCoordinateSystem.height = measurements.height
        node.modifierStack.onMeasureChange()
    }

    internal val measureIntrinsics =
        IntrinsicMeasureBlock { dimension, size, crossAxisSize ->
            val scope = SimpleMeasureScope(layoutDirection)
            with(node.measurePolicy.value) {
                if (dimension == IntrinsicDimension.Width) {
                    if (size == IntrinsicSize.Min) {
                        scope.minIntrinsicWidth(childMeasurables, crossAxisSize)
                    } else {
                        scope.maxIntrinsicWidth(childMeasurables, crossAxisSize)
                    }
                } else {
                    if (size == IntrinsicSize.Min) {
                        scope.minIntrinsicHeight(childMeasurables, crossAxisSize)
                    } else {
                        scope.maxIntrinsicHeight(childMeasurables, crossAxisSize)
                    }
                }
            }
        }

    override fun minIntrinsicWidth(height: Dp): Dp {
        return node.modifierStack.modifyIntrinsic(
            IntrinsicSize.Min,
            IntrinsicDimension.Width,
            height,
            measureIntrinsics
        )
    }

    override fun maxIntrinsicWidth(height: Dp): Dp {
        return node.modifierStack.modifyIntrinsic(
            IntrinsicSize.Max,
            IntrinsicDimension.Width,
            height,
            measureIntrinsics
        )
    }

    override fun minIntrinsicHeight(width: Dp): Dp {
        return node.modifierStack.modifyIntrinsic(
            IntrinsicSize.Min,
            IntrinsicDimension.Height,
            width,
            measureIntrinsics
        )
    }

    override fun maxIntrinsicHeight(width: Dp): Dp {
        return node.modifierStack.modifyIntrinsic(
            IntrinsicSize.Max,
            IntrinsicDimension.Height,
            width,
            measureIntrinsics
        )
    }

}