package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createMeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.layout.*
import com.wolfyscript.viewportl.ui.modifier.LayoutWeightModifier
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.ModifierTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

/**
 * Creates a horizontal row layout that arranges its children in a single row.
 *
 * The children are laid out horizontally according to the specified [horizontalArrangement]
 * and aligned vertically according to the specified [verticalAlignment]. Each child can
 * be given a [RowScope.weight] to control its relative width within the row.
 *
 * @param modifier The modifier stack builder applied to this row layout node.
 * @param horizontalArrangement Defines how the children are arranged along the horizontal axis.
 * @param verticalAlignment Defines how the children are aligned along the vertical axis.
 * @param content The composable lambda that produces the children of this row.
 */
@Composable
fun Row(
    modifier: ModifierStackBuilder = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit,
) {
    Layout(
        modifier,
        content = { RowScopeImpl.content() },
        MeasurePolicies.row.resolveOrThrow()
            .createTypedMeasurePolicy(RowMeasurePolicy(horizontalArrangement, verticalAlignment))
    )
}

/**
 * Scope available to children of a row layout, providing layout-specific modifiers
 * that control how a child participates in the horizontal space distribution.
 */
interface RowScope {

    /**
     * Assigns a relative weight to this child within a row layout, determining
     * the proportion of available horizontal space allocated to it compared to
     * other weighted siblings.
     *
     * @param weight The relative weight of this child. A higher value means this
     *        child receives a larger share of the remaining horizontal space
     *        after fixed-size children have been laid out. Must be non-negative.
     * @param fill Whether to expand this child to fill its weighted allocation.
     *        When `true`, the child is given the full weighted width as its
     *        maximum constraint. When `false`, the child is measured with only
     *        its intrinsic size and then centered within its allocated space.
     *        Defaults to `true`.
     * @return The [ModifierStackBuilder] with the weight modifier applied to this
     *        child's layout participation.
     */
    fun ModifierStackBuilder.weight(weight: Float, fill: Boolean = true): ModifierStackBuilder

}

internal object RowScopeImpl : RowScope {

    override fun ModifierStackBuilder.weight(
        weight: Float,
        fill: Boolean,
    ): ModifierStackBuilder {
        require(weight > 0f) { "invalid weight: $weight: weight must be > 0" }
        return push(ModifierTypes.layoutWeight, LayoutWeightModifier(weight, fill))
    }

}

internal fun Registry<MeasurePolicyType<*>>.registerRowMeasurePolicy() {
    register(MeasurePolicies.row.key.key, createMeasurePolicyType(RowMeasurePolicy.STREAM_CODEC))
}

class RowMeasurePolicy internal constructor(
    val horizontalArrangement: Arrangement.Horizontal,
    val verticalAlignment: Alignment.Vertical,
) : MeasurePolicy, LayoutAxisMeasurePolicy {

    override val orientation: LayoutOrientation = LayoutOrientation.Horizontal

    companion object {

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RowMeasurePolicy> = StreamCodec.composite(
            Arrangement.Horizontal.STREAM_CODEC, RowMeasurePolicy::horizontalArrangement,
            Alignment.Vertical.STREAM_CODEC, RowMeasurePolicy::verticalAlignment
        ) { horizontalArrangement, verticalAlignment ->
            RowMeasurePolicy(horizontalArrangement, verticalAlignment)
        }

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements = measure(
        this,
        measurables,
        mainAxisMin = constraints.minWidth,
        crossAxisMin = constraints.minHeight,
        mainAxisMax = constraints.maxWidth,
        crossAxisMax = constraints.maxHeight
    )

    override fun Placeable.mainAxisSize(): Dp = width

    override fun Placeable.crossAxisSize(): Dp = height

    override fun createConstraints(
        mainAxisMin: Dp,
        mainAxisMax: Dp,
        crossAxisMin: Dp,
        crossAxisMax: Dp,
    ): Constraints = Constraints(
        mainAxisMin,
        mainAxisMax,
        crossAxisMin,
        crossAxisMax
    )

    override fun arrangeMainAxis(
        measureScope: MeasureScope,
        mainAxisSpace: Dp,
        mainAxisChildSizes: Array<Dp>,
    ): Array<Dp> = horizontalArrangement.arrange(
        mainAxisSpace,
        measureScope.layoutDirection,
        mainAxisChildSizes
    )

    override fun placeItems(
        measureScope: MeasureScope,
        placeables: Array<Placeable?>,
        mainAxisPositions: Array<Dp>,
        mainAxisSpace: Dp,
        crossAxisSpace: Dp,
    ): Measurements = with(measureScope) {
        layout(mainAxisSpace, crossAxisSpace) {
            placeables.forEachIndexed { index, placeable ->
                placeable?.place(
                    mainAxisPositions[index],
                    verticalAlignment.align(placeable.height, crossAxisSpace)
                )
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Dp): Dp {
        return IntrinsicMeasurement.intrinsicMainAxisSize(
            measurables,
            { minIntrinsicWidth(it) },
            height
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Dp): Dp {
        return IntrinsicMeasurement.intrinsicMainAxisSize(
            measurables,
            { maxIntrinsicWidth(it) },
            height
        )
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Dp): Dp {
        return IntrinsicMeasurement.intrinsicCrossAxisSize(
            measurables,
            { maxIntrinsicWidth(it) },
            { minIntrinsicHeight(it) },
            width
        )
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Dp): Dp {
        return IntrinsicMeasurement.intrinsicCrossAxisSize(
            measurables,
            { maxIntrinsicWidth(it) },
            { maxIntrinsicHeight(it) },
            width
        )
    }

}
