package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

class CompositionComplete(
    val runtimeId: Long,
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<CompositionComplete>("compose/complete")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionComplete> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionComplete::runtimeId,
        ) { id ->
            CompositionComplete(id)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionComplete> = TYPE
}
