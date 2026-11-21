package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createMeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.layout.*
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

/**
 * Creates a box layout that arranges its children on top of each other.
 *
 * All children are placed at the same position within the box, determined by
 * [contentAlignment]. The box's size is determined by the largest child.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack
 *        applied to this box layout node.
 * @param contentAlignment The [Alignment.HorizontalAndVertical] strategy used to position
 *        all children within the box. Defaults to [Alignment.TopStart].
 * @param propagateMinConstraints Whether to propagate minimum width and height constraints
 *        from the incoming [Constraints] to children. When `true`, children are measured with
 *        the full constraints (including minimums); when `false`, children receive only
 *        maximum constraints. Defaults to `false`.
 * @param content The composable lambda that produces the children to be laid out
 *        inside this box.
 */
@Composable
fun Box(
    modifier: ModifierStackBuilder = Modifier,
    contentAlignment: Alignment.HorizontalAndVertical = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier,
        content = content,
        MeasurePolicies.box.resolveOrThrow()
            .createTypedMeasurePolicy(BoxMeasurePolicy(contentAlignment, propagateMinConstraints))
    )
}

/**
 * Creates a layout node with no children, using the empty box measure policy. It does not accept
 * any child composables.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack
 *        applied to this layout node.
 */
@Composable
fun Box(modifier: ModifierStackBuilder) {
    Layout(
        modifier,
        content = {},
        MeasurePolicies.boxEmpty.resolveOrThrow()
            .createTypedMeasurePolicy(EmptyBoxMeasurePolicy)
    )
}

internal fun Registry<MeasurePolicyType<*>>.registerBoxMeasurePolicy() {
    register(MeasurePolicies.box.key.key, createMeasurePolicyType(BoxMeasurePolicy.STREAM_CODEC))
    register(MeasurePolicies.boxEmpty.key.key, createMeasurePolicyType(EmptyBoxMeasurePolicyImpl.STREAM_CODEC))
}

private val EmptyBoxMeasurePolicy = EmptyBoxMeasurePolicyImpl()

/**
 * A [MeasurePolicy] that produces an empty box layout, ignoring all child measurables.
 */
class EmptyBoxMeasurePolicyImpl internal constructor() : MeasurePolicy {

    companion object {
        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, EmptyBoxMeasurePolicyImpl> =
            StreamCodec.unit(EmptyBoxMeasurePolicy)
    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements {
        return layout(constraints.minWidth, constraints.minHeight) {}
    }

}

class BoxMeasurePolicy internal constructor(
    val contentAlignment: Alignment.HorizontalAndVertical = Alignment.TopStart,
    val propagateMinConstraints: Boolean = false,
) : MeasurePolicy {

    companion object {

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, BoxMeasurePolicy> = StreamCodec.composite(
            Alignment.HorizontalAndVertical.STREAM_CODEC, BoxMeasurePolicy::contentAlignment,
            ByteBufCodecs.BOOL, BoxMeasurePolicy::propagateMinConstraints
        ) { contentAlignment, propagateMinConstraints ->
            BoxMeasurePolicy(contentAlignment, propagateMinConstraints)
        }

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements {
        if (measurables.isEmpty()) {
            return layout(constraints.minWidth, constraints.minHeight) {}
        }

        val contentConstraints = if (propagateMinConstraints) {
            constraints
        } else {
            Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
        }

        if (measurables.size == 1) {
            val placeable = measurables[0].measure(contentConstraints)
            val width = max(constraints.minWidth, placeable.width)
            val height = max(constraints.minHeight, placeable.height)

            return layout(width, height) {
                val offset = contentAlignment.align(
                    Offset(placeable.width, placeable.height),
                    Offset(width, height),
                    layoutDirection
                )
                placeable.place(offset.x, offset.y)
            }
        }

        val placeables = arrayOfNulls<Placeable>(measurables.size)
        var width = contentConstraints.minWidth
        var height = contentConstraints.minHeight

        for ((index, measurable) in measurables.withIndex()) {
            val placeable = measurable.measure(contentConstraints)
            placeables[index] = placeable
            width = max(width, placeable.width)
            height = max(height, placeable.height)
        }

        return layout(width, height) {
            for (placeable in placeables) {
                placeable?.let {
                    val offset =
                        contentAlignment.align(Offset(it.width, it.height), Offset(width, height), layoutDirection)
                    placeable.place(offset.x, offset.y)
                }
            }
        }
    }
}
