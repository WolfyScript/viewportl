package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.toKey
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.layout.registerIntrinsicModifiers
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

fun <T: ModifierData<N>, N: ModifierNode> createModifierType(
    dataType: Class<T>,
    nodeType: Class<N>,
    streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>? = null
): ModifierType<T, *> {
    return SimpleModifierType(streamCodec, dataType, nodeType)
}

fun Registry<ModifierType<*, *>>.registerModifierTypes(): Registry<ModifierType<*, *>> {
    registerClickableModifier()
    registerInventoryDrawModifier()
    registerLayoutModifier()
    registerSlotInputModifier()
    registerScrollSelectableModifier()
    registerScrollModifier()
    registerTextInputModifier()
    registerTextFieldContentModifier()
    registerSliderModifier()
    registerPlayerFaceModifier()

    registerSizeModifier()
    registerDefaultMinSizeModifier()
    registerIntrinsicModifiers()
    registerFillModifier()
    registerPaddingModifier()
    registerLayoutWeightModifier()
    registerTextureModifier()
    registerBackgroundModifier()
    registerItemDisplayModifier()
    registerTextModifier()
    registerTooltipModifier()

    return this
}

/**
 * A registered type of [ModifierData], carrying the [StreamCodec] used to encode and
 * decode its [ModifierData] values over the network.
 *
 * Modifier types are registered in the Viewportl modifier registry (see
 * [registerModifierTypes]) and resolved by their key when a [ModifierData] needs to be
 * encoded or decoded (see [STREAM_CODEC] and [DATA_STREAM_CODEC]).
 */
interface ModifierType<T: ModifierData<N>, N: ModifierNode> {

    companion object {

        /**
         * Wire codec for a [ModifierType]: writes its registry key as [Identifier] and
         * resolves the type from the Viewportl modifier registry.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ModifierType<*,*>> = StreamCodec.composite(
            Identifier.STREAM_CODEC, {
                ViewportlRegistryTypes.modifiers.resolveOrThrow().getKey(it)?.toMc()
                    ?: throw NoSuchElementException("No modifier type found for $it")
            }
        ) {
            ViewportlRegistryTypes.modifiers.resolveOrThrow()[it.toKey()]
                ?: throw NoSuchElementException("Could not find the modifier type of $it")
        }

        /**
         * Wire codec for a single [ModifierData]: writes the modifier's type [Identifier],
         * followed by the type-specific data as defined by the registered [ModifierType].
         *
         * @throws IllegalArgumentException if the data is not a [CustomPacketPayload] (i.e. not
         * wire-encodable) or no [ModifierType] is registered for its type
         */
        val DATA_STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ModifierData<*>> = object : StreamCodec<RegistryFriendlyByteBuf, ModifierData<*>> {

            override fun encode(output: RegistryFriendlyByteBuf, value: ModifierData<*>) {
                val id = typeOf(value)
                Identifier.STREAM_CODEC.encode(output, id)
                codecFor(id).encode(output, value)
            }

            override fun decode(input: RegistryFriendlyByteBuf): ModifierData<*> {
                val id = Identifier.STREAM_CODEC.decode(input)
                return codecFor(id).decode(input)
            }

            @Suppress("UNCHECKED_CAST")
            private fun codecFor(id: Identifier): StreamCodec<in RegistryFriendlyByteBuf, ModifierData<*>> {
                return (ViewportlRegistryTypes.modifiers.resolveOrThrow()[id.toKey()]?.streamCodec
                    ?: throw IllegalArgumentException("No modifier type registered for $id")) as StreamCodec<in RegistryFriendlyByteBuf, ModifierData<*>>
            }

            private fun typeOf(data: ModifierData<*>): Identifier {
                val payload = data as? CustomPacketPayload
                    ?: throw IllegalArgumentException(
                        "Modifier data of type ${data::class.qualifiedName} is not a CustomPacketPayload and cannot be sent over the network"
                    )
                return payload.type().id
            }

        }

    }

    val dataType: Class<T>

    val nodeType: Class<N>

    val streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>?

}

private class SimpleModifierType<T: ModifierData<N>, N: ModifierNode>(
    override val streamCodec: StreamCodec<in RegistryFriendlyByteBuf, T>?,
    override val dataType: Class<T>,
    override val nodeType: Class<N>
) : ModifierType<T, N>
