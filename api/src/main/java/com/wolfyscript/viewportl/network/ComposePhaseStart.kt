package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.ValuePhase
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
class ComposePhaseStart(
    val runtimeId: Long,
    val valuePhase: ValuePhase
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ComposePhaseStart>("compose/phase_start")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ComposePhaseStart> = StreamCodec.composite(
            ByteBufCodecs.LONG, ComposePhaseStart::runtimeId,
            ValuePhase.STREAM_CODEC, ComposePhaseStart::valuePhase
        ) { id, phase ->
            ComposePhaseStart(id, phase)
        }

    }

    override fun type(): CustomPacketPayload.Type<ComposePhaseStart> = TYPE
}
