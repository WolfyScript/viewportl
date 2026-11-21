package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createMeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Placeable
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.IntrinsicMeasurable
import com.wolfyscript.viewportl.ui.layout.IntrinsicMeasureScope
import com.wolfyscript.viewportl.ui.layout.IntrinsicMeasurement
import com.wolfyscript.viewportl.ui.layout.LayoutAxisMeasurePolicy
import com.wolfyscript.viewportl.ui.layout.LayoutOrientation
import com.wolfyscript.viewportl.ui.layout.Measurable
import com.wolfyscript.viewportl.ui.layout.MeasureScope
import com.wolfyscript.viewportl.ui.layout.Measurements
import com.wolfyscript.viewportl.ui.modifier.LayoutWeightModifier
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.ModifierTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

/**
 * Creates a vertical layout that arranges its children in a single column from top to bottom.
 *
 * Each child is placed below the previous one, with positioning governed by the
 * [verticalArrangement] and [horizontalAlignment] parameters. Children can opt into
 * weighted sizing through the [ColumnScope.weight] modifier within the [content] scope.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack
 *        applied to this column layout node.
 * @param verticalArrangement Defines how children are spaced along the vertical (main) axis.
 * @param horizontalAlignment Defines how each child is positioned along the horizontal
 *        (cross) axis within the available width.
 * @param content The composable lambda that produces the children of this column.
 *        The lambda is scoped to [ColumnScope], allowing access to column-specific
 *        modifiers such as weight-based sizing.
 */
@Composable
fun Column(
    modifier: ModifierStackBuilder = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        modifier,
        content = {
            ColumnScopeImpl.content()
        },
        MeasurePolicies.column.resolveOrThrow()
            .createTypedMeasurePolicy(ColumnMeasurePolicy(verticalArrangement, horizontalAlignment))
    )
}

/**
 * Scope for children within a column layout, providing access to column-specific
 * modifier extensions such as [weight] for proportional space distribution.
 */
interface ColumnScope {

    /**
     * Applies a proportional weight modifier to this child within a column layout,
     * allowing it to claim a share of the remaining vertical space.
     *
     * @param weight The proportional weight factor for this child relative to other weighted
     *        children in the same column. Must be a non-negative value.
     * @param fill Whether this child should fill the available space allocated by its weight.
     *        When `true`, the child expands to occupy the full weighted portion; when `false`,
     *        the child is measured at its natural size within the weighted bounds.
     * @return The [ModifierStackBuilder] with the weight modifier applied to its stack.
     */
    fun ModifierStackBuilder.weight(weight: Float, fill: Boolean = true): ModifierStackBuilder

}

internal object ColumnScopeImpl : ColumnScope {

    override fun ModifierStackBuilder.weight(
        weight: Float,
        fill: Boolean,
    ): ModifierStackBuilder {
        require(weight > 0f) { "invalid weight: $weight: weight must be > 0" }
        return push(ModifierTypes.layoutWeight, LayoutWeightModifier(weight, fill))
    }

}

internal fun Registry<MeasurePolicyType<*>>.registerColumnMeasurePolicy() {
    register(MeasurePolicies.column.key.key, createMeasurePolicyType(ColumnMeasurePolicy.STREAM_CODEC))
}

class ColumnMeasurePolicy internal constructor(
    val verticalArrangement: Arrangement.Vertical,
    val horizontalAlignment: Alignment.Horizontal,
) : MeasurePolicy, LayoutAxisMeasurePolicy {

    override val orientation: LayoutOrientation = LayoutOrientation.Vertical

    companion object {

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ColumnMeasurePolicy> = StreamCodec.composite(
            Arrangement.Vertical.STREAM_CODEC, ColumnMeasurePolicy::verticalArrangement,
            Alignment.Horizontal.STREAM_CODEC, ColumnMeasurePolicy::horizontalAlignment
        ) { verticalArrangement, horizontalAlignment ->
            ColumnMeasurePolicy(verticalArrangement, horizontalAlignment)
        }

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements = measure(
        this,
        measurables,
        mainAxisMin = constraints.minHeight,
        crossAxisMin = constraints.minWidth,
        mainAxisMax = constraints.maxHeight,
        crossAxisMax = constraints.maxWidth
    )

    override fun Placeable.mainAxisSize(): Dp = height

    override fun Placeable.crossAxisSize(): Dp = width

    override fun createConstraints(
        mainAxisMin: Dp,
        mainAxisMax: Dp,
        crossAxisMin: Dp,
        crossAxisMax: Dp,
    ): Constraints = Constraints(
        crossAxisMin,
        crossAxisMax,
        mainAxisMin,
        mainAxisMax
    )

    override fun arrangeMainAxis(
        measureScope: MeasureScope,
        mainAxisSpace: Dp,
        mainAxisChildSizes: Array<Dp>,
    ): Array<Dp> = verticalArrangement.arrange(
        mainAxisSpace,
        mainAxisChildSizes
    )

    override fun placeItems(
        measureScope: MeasureScope,
        placeables: Array<Placeable?>,
        mainAxisPositions: Array<Dp>,
        mainAxisSpace: Dp,
        crossAxisSpace: Dp,
    ): Measurements = with(measureScope) {
        layout(crossAxisSpace, mainAxisSpace) {
            placeables.forEachIndexed { index, placeable ->
                placeable?.place(
                    horizontalAlignment.align(placeable.width, crossAxisSpace, layoutDirection),
                    mainAxisPositions[index]
                )
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Dp): Dp {
        return IntrinsicMeasurement.intrinsicCrossAxisSize(
            measurables,
            { maxIntrinsicHeight(it) },
            { minIntrinsicWidth(it) },
            height
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Dp): Dp {
        return IntrinsicMeasurement.intrinsicCrossAxisSize(
            measurables,
            { maxIntrinsicHeight(it) },
            { maxIntrinsicWidth(it) },
            height
        )
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Dp): Dp {
        return IntrinsicMeasurement.intrinsicMainAxisSize(
            measurables,
            { minIntrinsicHeight(it) },
            width
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Dp): Dp {
        return IntrinsicMeasurement.intrinsicMainAxisSize(
            measurables,
            { maxIntrinsicHeight(it) },
            width
        )
    }
}
