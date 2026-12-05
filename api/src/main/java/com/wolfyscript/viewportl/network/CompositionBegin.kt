package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

class CompositionBegin(
    val runtimeId: Long,
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<CompositionBegin>("compose/begin")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionBegin> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionBegin::runtimeId,
        ) { id ->
            CompositionBegin(id)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionBegin> = TYPE
}
