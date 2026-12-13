package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.ScafallProvider
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import java.util.*

/**
 * S2C: Signals that the output values of the [com.wolfyscript.viewportl.ui.ValueProvider]s with the given ids
 * have changed on the server.
 *
 * Decoding happens on the client's network thread at packet-read time and resolves each value
 * uuid's codec from [GlobalValueSyncCodecs][com.wolfyscript.viewportl.network.GlobalValueSyncCodecs].
 * The codecs are registered before this payload can arrive: the client only sends
 * [ValueSyncReady][com.wolfyscript.viewportl.network.ValueSyncReady] after it applied the composition
 * batch (all codecs registered), and the server only sends values in response to that ack.
 */
class ValueUpdate(
    val runtimeId: Long,
    val refresh: Boolean,
    val values: Map<UUID, Value<*>>,
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ValueUpdate>("compose/value_update")

        private val VALUE_MAP_CODEC: StreamCodec<RegistryFriendlyByteBuf, Map<UUID, Value<*>>> = object : StreamCodec<RegistryFriendlyByteBuf, Map<UUID, Value<*>>> {

            override fun encode(output: RegistryFriendlyByteBuf, value: Map<UUID, Value<*>>) {
                ByteBufCodecs.writeCount(output, value.values.size, Int.MAX_VALUE)
                for ((key, value) in value) {
                    UUIDUtil.STREAM_CODEC.encode(output, key)
                    encodeTypedValue(output, value)
                }
            }

            override fun decode(input: RegistryFriendlyByteBuf): Map<UUID, Value<*>> {
                val count = ByteBufCodecs.readCount(input, Int.MAX_VALUE)
                return buildMap(count) {
                    for (i in 0 until count) {
                        val key = UUIDUtil.STREAM_CODEC.decode(input)
                        val codec = GlobalValueSyncCodecs.getCodecById(key)
                        if (codec == null) {
                            ScafallProvider.get().logger.warn(
                                "[ValueSync] No codec registered for value uuid {}; skipping", key
                            )
                            continue
                        }
                        val value = decodeTypedValue(input, codec)
                        put(key, value)
                    }
                }
            }

            private fun <T: Any> encodeTypedValue(output: RegistryFriendlyByteBuf, value: Value<T>) {
                value.codec.encode(output, value.value)
            }

            private fun <T: Any> decodeTypedValue(input: RegistryFriendlyByteBuf, codec: StreamCodec<in RegistryFriendlyByteBuf, T>) : Value<T> {
                return Value(codec, codec.decode(input))
            }

        }

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ValueUpdate> = StreamCodec.composite(
            ByteBufCodecs.LONG, ValueUpdate::runtimeId,
            ByteBufCodecs.BOOL, ValueUpdate::refresh,
            VALUE_MAP_CODEC, ValueUpdate::values
        ) { runtimeId, refresh, values -> ValueUpdate(runtimeId, refresh, values) }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    class Value<T: Any>(val codec: StreamCodec<in RegistryFriendlyByteBuf, T>, val value: T)

}

/**
 * A plain local carrier pairing the [StreamCodec] used to (de)encode a syncable value with its [Class].
 *
 * This is constructed inline by the value holders that sync values (see
 * [com.wolfyscript.viewportl.ui.SyncSlot]); it is never resolved from a registry and its [codec] never
 * travels on the wire.
 */
class ValueType<T : Any>(val codec: StreamCodec<in RegistryFriendlyByteBuf, T>, val clazz: Class<T>) {

    override fun toString(): String {
        return "($clazz: $codec)"
    }

}