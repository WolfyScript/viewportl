package com.wolfyscript.viewportl.ui.modifier

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

fun <T: ModifierData<N>, N: ModifierNode> ModifierType<T, N>.createTypedModifier(data: T): TypedModifier<T, N> {
    return TypedModifier(this, data)
}

class TypedModifier<T, N> internal constructor(val type: ModifierType<T, N>, val value: T) where N: ModifierNode, T: ModifierData<N>  {

    // Structural equality on type + data: lets modifier stacks compare equal across
    // recompositions when the same stable (remembered) data is reused, so the reusable
    // node's update block (androidx.compose.runtime.Updater.set) skips re-registration.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TypedModifier<*, *>) return false
        return type == other.type && value == other.value
    }

    override fun hashCode(): Int {
        return 31 * type.hashCode() + value.hashCode()
    }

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
