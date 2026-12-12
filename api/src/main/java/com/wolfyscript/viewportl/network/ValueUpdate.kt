package com.wolfyscript.viewportl.network

import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import java.util.*

/**
 * S2C: Signals that the output values of the [com.wolfyscript.viewportl.ui.ValueProvider]s with the given ids
 * have changed on the server.
 */
class ValueUpdate(
    val runtimeId: Long,
    val refresh: Boolean,
    val values: Map<UUID, ByteArray>,
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ValueUpdate>("compose/value_update")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ValueUpdate> = StreamCodec.composite(
            ByteBufCodecs.LONG, ValueUpdate::runtimeId,
            ByteBufCodecs.BOOL, ValueUpdate::refresh,
            ByteBufCodecs.map(
                { size -> HashMap(size) },
                UUIDUtil.STREAM_CODEC,
                // Length-prefixed opaque value bytes (varint length + raw bytes); decoded lazily by the receiver.
                ByteBufCodecs.BYTE_ARRAY
            ), ValueUpdate::values
        ) { runtimeId, refresh, values -> ValueUpdate(runtimeId, refresh, values) }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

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