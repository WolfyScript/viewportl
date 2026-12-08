package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.toKey
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import java.util.*

/**
 * S2C: Signals that the output value of the [com.wolfyscript.viewportl.ui.ValueProvider] with [id] has changed on the server.
 */
class ValueUpdate(
    val runtimeId: Long,
    val refresh: Boolean,
    val values: Map<UUID, TypedSyncValue<*>>,
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ValueUpdate>("compose/value_update")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ValueUpdate> = StreamCodec.composite(
            ByteBufCodecs.LONG, ValueUpdate::runtimeId,
            ByteBufCodecs.BOOL, ValueUpdate::refresh,
            ByteBufCodecs.map(
                { size -> HashMap(size) },
                UUIDUtil.STREAM_CODEC,
                TypedSyncValue.STREAM_CODEC
            ), ValueUpdate::values
        ) { runtimeId, refresh, values -> ValueUpdate(runtimeId, refresh, values) }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

class ValueType<T : Any>(val codec: StreamCodec<in RegistryFriendlyByteBuf, T>, val clazz: Class<T>) {

    companion object {
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ValueType<*>> = StreamCodec.composite(
            Identifier.STREAM_CODEC,
            {
                val registry = ViewportlRegistryTypes.syncValueCodecs.resolveOrThrow()
                return@composite registry.getKey(it)?.toMc()
                    ?: throw IllegalStateException("Can't encode ValueType<*> without stream codec")
            },
        ) {
            val registry = ViewportlRegistryTypes.syncValueCodecs.resolveOrThrow()
            registry[it.toKey()] ?: throw IllegalStateException("Can't decode unknown ValueType $it")
        }
    }

    override fun toString(): String {
        return "($clazz: $codec)"
    }

}

data class TypedSyncValue<T : Any>(val type: ValueType<T>, val value: T) {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TypedSyncValue<*>> =
            object : StreamCodec<RegistryFriendlyByteBuf, TypedSyncValue<*>> {

                override fun encode(output: RegistryFriendlyByteBuf, value: TypedSyncValue<*>) {
                    encodeTypedValue(output, value)
                }

                override fun decode(input: RegistryFriendlyByteBuf): TypedSyncValue<*> {
                    val registry = ViewportlRegistryTypes.syncValueCodecs.resolveOrThrow()
                    val typeId = Identifier.STREAM_CODEC.decode(input).toKey()
                    val type = registry[typeId]
                    if (type != null) {
                        val decodedValue = decodeTypedValue(input, type)
                        return decodedValue
                    }
                    throw IllegalStateException("Can't decode TypedModifier<*,*> without stream codec")
                }

                private fun <T : Any> decodeTypedValue(
                    input: RegistryFriendlyByteBuf,
                    type: ValueType<T>,
                ): TypedSyncValue<T> {
                    return TypedSyncValue(type, type.codec.decode(input))
                }

                private fun <T : Any> encodeTypedValue(output: RegistryFriendlyByteBuf, typedValue: TypedSyncValue<T>) {
                    val registry = ViewportlRegistryTypes.syncValueCodecs.resolveOrThrow()
                    val codecKey = registry.getKey(typedValue.type)
                        ?: throw IllegalStateException("Can't encode TypedValue<*> without stream codec")
                    Identifier.STREAM_CODEC.encode(output, codecKey.toMc())
                    typedValue.type.codec.encode(output, typedValue.value)
                }
            }

    }

    override fun toString(): String {
        return "($value: $type)"
    }

}
