package com.wolfyscript.viewportl.ui.measurement

import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Measurable
import com.wolfyscript.viewportl.ui.layout.MeasureScope
import com.wolfyscript.viewportl.ui.layout.Measurements
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.MeasurePolicies
import com.wolfyscript.viewportl.ui.layout.constrainHeight
import com.wolfyscript.viewportl.ui.layout.constrainWidth
import com.wolfyscript.viewportl.ui.layout.dp
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

internal fun Registry<MeasurePolicyType<*>>.registerRootMeasurePolicy() {
    register(MeasurePolicies.root.key.key, createMeasurePolicyType(RootMeasurePolicy.STREAM_CODEC))
}

class RootMeasurePolicy : MeasurePolicy {

    companion object {

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RootMeasurePolicy> =
            StreamCodec.unit(RootMeasurePolicy())

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements {
        return when {
            measurables.isEmpty() -> {
                layout(constraints.minWidth, constraints.minHeight) {}
            }

            measurables.size == 1 -> {
                val placeable = measurables.first().measure(constraints)

                layout(constraints.constrainWidth(placeable.width), constraints.constrainHeight(placeable.height)) {
                    placeable.place(Dp.Zero, Dp.Zero)
                }
            }

            else -> {
                val placeables = measurables.map { it.measure(constraints) }

                var maxWidth = Dp.Zero
                var maxHeight = Dp.Zero
                for (placeable in placeables) {
                    maxWidth = maxOf(placeable.width.value, maxWidth.value).dp
                    maxHeight = maxOf(placeable.height.value, maxHeight.value).dp
                }

                layout(constraints.constrainWidth(maxWidth), constraints.constrainHeight(maxHeight)) {
                    for (placeable in placeables) {
                        placeable.place(Dp.Zero, Dp.Zero)
                    }
                }
            }
        }
    }


}