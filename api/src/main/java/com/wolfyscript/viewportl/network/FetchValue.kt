package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.ValuePhase
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import java.util.UUID

/**
 * C2S: Requests the current value from the server view value index
 *
 * @param id The id of the value in the active views value index
 * @param valuePhase The phase in which this value was requested
 */
class FetchValue(
    val id: UUID,
    val valuePhase: ValuePhase
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<FetchValue>("compose/fetch_value")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, FetchValue> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, FetchValue::id,
            ValuePhase.STREAM_CODEC, FetchValue::valuePhase
        ) { id, phase ->
            FetchValue(id, phase)
        }

    }

    override fun type(): CustomPacketPayload.Type<FetchValue> = TYPE
}
