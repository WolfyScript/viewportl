package com.wolfyscript.viewportl.ui.measurement

import com.wolfyscript.scafall.identifier.toKey
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.registerBoxMeasurePolicy
import com.wolfyscript.viewportl.foundation.registerColumnMeasurePolicy
import com.wolfyscript.viewportl.foundation.registerFlowMeasurePolicy
import com.wolfyscript.viewportl.foundation.registerRowMeasurePolicy
import com.wolfyscript.viewportl.foundation.registerSlotMeasurePolicy
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.ui.registerEmptyMeasurePolicy
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.Identifier

fun <T: MeasurePolicy> createMeasurePolicyType(
    streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>
): MeasurePolicyType<T> {
    return SimpleMeasurePolicyType(streamCodec)
}

fun Registry<MeasurePolicyType<*>>.registerMeasurePolicies(): Registry<MeasurePolicyType<*>> {
    registerBoxMeasurePolicy()
    registerRowMeasurePolicy()
    registerColumnMeasurePolicy()
    registerFlowMeasurePolicy()
    registerEmptyMeasurePolicy()
    registerRootMeasurePolicy()
    registerSlotMeasurePolicy()

    return this
}

interface MeasurePolicyType<T: MeasurePolicy> {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MeasurePolicyType<*>> = StreamCodec.composite(
            Identifier.STREAM_CODEC, {
                ViewportlRegistryTypes.measurePolicies.resolveOrThrow().getKey(it)?.toMc()
                    ?: throw NoSuchElementException("No measure policy found for $it")
            }
        ) {
            ViewportlRegistryTypes.measurePolicies.resolveOrThrow()[it.toKey()]
                ?: throw NoSuchElementException("Could not find the measure policy of type $it")
        }

    }

    val streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>

}

private class SimpleMeasurePolicyType<T: MeasurePolicy>(
    override val streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>
) : MeasurePolicyType<T>
