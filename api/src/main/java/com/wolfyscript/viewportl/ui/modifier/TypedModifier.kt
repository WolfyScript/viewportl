package com.wolfyscript.viewportl.ui.modifier

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

fun <T: ModifierData<N>, N: ModifierNode> ModifierType<T, N>.createTypedModifier(data: T): TypedModifier<T, N> {
    return TypedModifier(this, data)
}

class TypedModifier<T, N> internal constructor(val type: ModifierType<T, N>, val value: T) where N: ModifierNode, T: ModifierData<N>  {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TypedModifier<*, *>> = object : StreamCodec<RegistryFriendlyByteBuf, TypedModifier<*,*>> {

            override fun encode(output: RegistryFriendlyByteBuf, value: TypedModifier<*,*>) {
                encodeModifier(output, value)
            }

            override fun decode(input: RegistryFriendlyByteBuf): TypedModifier<*,*> {
                val modifierType = ModifierType.STREAM_CODEC.decode(input)
                val decodedValue = decodeTypedModifier(input, modifierType)
                if (decodedValue != null) {
                    return decodedValue
                }
                throw IllegalStateException("Can't decode TypedModifier<*,*> without stream codec")
            }

            private fun <T: ModifierData<N>, N: ModifierNode> decodeTypedModifier(input: RegistryFriendlyByteBuf, type: ModifierType<T,N>): TypedModifier<T, N>? {
                if (type.streamCodec == null)
                    return null
                return TypedModifier(type, type.streamCodec!!.decode(input))
            }

            private fun <T: ModifierData<*>> encodeModifier(output: RegistryFriendlyByteBuf, modifier: TypedModifier<T,*>) {
                ModifierType.STREAM_CODEC.encode(output, modifier.type)
                if (modifier.type.streamCodec != null) {
                    modifier.type.streamCodec!!.encode(output, modifier.value)
                }
            }
        }

    }

}
