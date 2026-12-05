package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Requests the current value from the server view value index
 *
 * @param id The id of the value in the active views value index
 * @param valuePhase The phase in which this value was requested
 */
class ComposePhaseEnd(
    val runtimeId: Long
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ComposePhaseEnd>("compose/phase_end")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ComposePhaseEnd> = StreamCodec.composite(
            ByteBufCodecs.LONG, ComposePhaseEnd::runtimeId,
        ) { id -> ComposePhaseEnd(id) }

    }

    override fun type(): CustomPacketPayload.Type<ComposePhaseEnd> = TYPE
}
