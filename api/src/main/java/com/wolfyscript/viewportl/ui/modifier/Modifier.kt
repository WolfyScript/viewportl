package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.viewportl.ui.IntrinsicDimension
import com.wolfyscript.viewportl.ui.IntrinsicSize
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
    fun create(): N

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

    fun onAttach()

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
     * @return The [LayoutModification] accumulated from the [LayoutModifierNode]s in this stack.
     */
    fun modifyMeasure(nodeConstraints: Constraints): LayoutModification

    /**
     * Modifies the layout (outgoing [Measurements][com.wolfyscript.viewportl.ui.layout.Measurements]) using the calculated size and offset instructions from [modifyMeasure].
     *
     * When not yet measured by [modifyMeasure], returns the [initialMeasure] as is.
     */
    fun modifyLayout(initialMeasure: MeasureModification): MeasureModification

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