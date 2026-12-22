package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.viewportl.ui.IntrinsicDimension
import com.wolfyscript.viewportl.ui.IntrinsicSize
import com.wolfyscript.viewportl.ui.LayoutCoordinates
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SimpleModifierStackBuilder
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import kotlin.reflect.KClass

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
    fun create(layoutNode: LayoutNode): N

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

    fun onAttach(layoutNode: LayoutNode)

    fun onDetach()

    fun onMeasurementsChanged() {}

    fun onLayoutChanged() {}

}

/**
 * A stack of [ModifierNodes][ModifierNode] applied to a [com.wolfyscript.viewportl.ui.Node]
 */
interface ModifierStack {

    /**
     * Modifies the incoming [nodeConstraints] using the [Modifiers][ModifierNode] in this stack.
     *
     * @param nodeConstraints the constraints imposed on the node by its parent
     * @param nodeIntrinsics resolves the intrinsic dimensions of the node's content, so that
     * [LayoutModifierNode]s can query them while the layout is modified
     * @return The [LayoutModification] accumulated from the [LayoutModifierNode]s in this stack.
     */
    fun modifyMeasure(nodeConstraints: Constraints, nodeIntrinsics: IntrinsicMeasureBlock): LayoutModification

    /**
     * Modifies the layout (outgoing [Measurements][com.wolfyscript.viewportl.ui.layout.Measurements]) using the calculated size and offset instructions from [modifyMeasure].
     *
     * When not yet measured by [modifyMeasure], returns the [initialMeasure] as is.
     */
    fun modifyLayout(coordinates: LayoutCoordinates): MeasureModification

    /**
     *
     * @param layoutDirection the layout direction to use for measuring
     * @param crossAxisSize the initial incoming cross axis size, e.g. height or width
     * @param modificationFn the method to use to modify the incoming crossAxisSize
     * @param nodeIntrinsics calculates the [com.wolfyscript.viewportl.ui.layout.IntrinsicMeasurable] intrinsics
     */
    fun modifyIntrinsic(
        intrinsicSize: IntrinsicSize,
        intrinsicDimension: IntrinsicDimension,
        crossAxisSize: Dp,
        nodeIntrinsics: IntrinsicMeasureBlock,
    ): Dp

    fun <T : ModifierNode> firstOfType(nodeType: KClass<T>): T?

    fun <T : ModifierNode> forEachOfType(nodeType: KClass<T>, block: (T) -> Unit)

    /**
     * The stateful [ModifierNode]s of this stack, in the same order as the
     * [ModifierData][ModifierData] entries of the stack builder they were built from.
     */
    val modifiers: List<ModifierNode>

    /**
     * Finds the closest parent coordinate system for this modifier node.
     * If the [modifier] is a [LayoutModifierNode] then it returns the stored coordinate system for that exact modifier.
     */
    fun getClosestCoordinateSystemFor(modifier: ModifierNode): LayoutCoordinates?

    /**
     * The pre-calculated viewport-space bounds of the given [modifier], as calculated by
     * the draw-preparation pass (see `prepareDrawTree`).
     *
     * Returns `null` if the bounds have not been calculated (yet), e.g. after a structural
     * modifier change and before the next layout pass.
     */
    fun getDrawBoundsFor(modifier: ModifierNode): DrawBounds?

    /**
     * The outer coordinate system visible to the parent [com.wolfyscript.viewportl.ui.Node]
     */
    val outerCoordinateSystem: LayoutCoordinates?

    val innerMeasurements: MeasureModification?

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

/**
 * Callback that builds the [ModifierStack]
 */
interface ModifierStackBuilder {

    fun push(modifier: TypedModifier<*, *>): ModifierStackBuilder

    fun <T : ModifierType<D, N>, D : ModifierData<N>, N: ModifierNode> push(type: ValueReference<ModifierType<*, *>, T>, modifier: D): ModifierStackBuilder

    val data: List<TypedModifier<*, *>>

}