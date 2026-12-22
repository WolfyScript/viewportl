package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createMeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Measurable
import com.wolfyscript.viewportl.ui.layout.MeasureScope
import com.wolfyscript.viewportl.ui.layout.Measurements
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.padding
import com.wolfyscript.viewportl.ui.modifier.requireSize
import com.wolfyscript.viewportl.ui.modifier.slotInput
import com.wolfyscript.viewportl.ui.modifier.texture
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

/**
 * Creates a composable node representing a single item slot with fixed size.
 *
 * The slot displays an item stack and enforces placement and removal constraints
 * via the provided predicates.
 *
 * @param value A supplier that returns the current [ItemStackSnapshot] displayed in the slot.
 * @param onValueChange A callback invoked whenever the value of the slot changes, receiving the new [ItemStackSnapshot].
 * @param canPlace A predicate that determines whether the given [ItemStackSnapshot] is allowed to be placed into the slot.
 * @param canTake A predicate that determines whether the given [ItemStackSnapshot] is allowed to be taken from the slot.
 */
@Composable
fun Slot(
    value: () -> ItemStackSnapshot,
    onValueChange: (ItemStackSnapshot) -> Unit = {},
    canPlace: (ItemStackSnapshot) -> Boolean = { true },
    canTake: (ItemStackSnapshot) -> Boolean = { true },
) {
    Layout(
        Modifier
            .requireSize(1.slots)
            .texture(Key.minecraft("container/slot"))
            .padding(1.dp)
            .slotInput(canPlace, canTake, onValueChange, value),
        content = {},
        MeasurePolicies.slot.resolveOrThrow().createTypedMeasurePolicy(SlotMeasurePolicy.instance)
    )
}

internal fun Registry<MeasurePolicyType<*>>.registerSlotMeasurePolicy() {
    register(MeasurePolicies.slot.key.key, createMeasurePolicyType(SlotMeasurePolicy.STREAM_CODEC))
}

class SlotMeasurePolicy : MeasurePolicy {

    companion object {

        val instance: SlotMeasurePolicy = SlotMeasurePolicy()

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SlotMeasurePolicy> = StreamCodec.unit(instance)

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements {
        return layout(constraints.maxWidth, constraints.maxHeight) {}
    }

}
