package com.wolfyscript.viewportl.ui.measurement

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

fun <T: MeasurePolicy> MeasurePolicyType<T>.createTypedMeasurePolicy(policy: T): TypedMeasurePolicy<T> {
    return TypedMeasurePolicy(this, policy)
}

class TypedMeasurePolicy<T: MeasurePolicy> internal constructor(val type: MeasurePolicyType<T>, val value: T) {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TypedMeasurePolicy<*>> = object : StreamCodec<RegistryFriendlyByteBuf, TypedMeasurePolicy<*>> {

            override fun encode(output: RegistryFriendlyByteBuf, value: TypedMeasurePolicy<*>) {
                encodePolicy(output, value)
            }

            override fun decode(input: RegistryFriendlyByteBuf): TypedMeasurePolicy<*> {
                val measurePolicyType = MeasurePolicyType.STREAM_CODEC.decode(input)
                return decodeTypedPolicy(input, measurePolicyType)
            }

            private fun <T: MeasurePolicy> decodeTypedPolicy(input: RegistryFriendlyByteBuf, type: MeasurePolicyType<T>): TypedMeasurePolicy<T> {
                return TypedMeasurePolicy(type, type.streamCodec.decode(input))
            }

            private fun <T: MeasurePolicy> encodePolicy(output: RegistryFriendlyByteBuf, policy: TypedMeasurePolicy<T>) {
                MeasurePolicyType.STREAM_CODEC.encode(output, policy.type)
                policy.type.streamCodec.encode(output, policy.value)
            }
        }

    }

}
