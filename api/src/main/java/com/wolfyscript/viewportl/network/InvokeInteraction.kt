package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Reports that an interaction (identified by a [LinkId]) was triggered
 * on the client.
 *
 * The server resolves the link in the [LinkIndex][LinkIndex]
 * of the runtime [runtimeId] and invokes the associated handler.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the interaction belongs to
 * @param link the link id of the triggered interaction
 * @param x the x coordinate of the interaction on the client (layout units)
 * @param y the y coordinate of the interaction on the client (layout units)
 */
class InvokeInteraction(
    val runtimeId: Long,
    val link: LinkId,
    val x: Int,
    val y: Int,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<InvokeInteraction> = createViewportlCustomPacketPayloadType("invoke_interaction")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, InvokeInteraction> = StreamCodec.composite(
            ByteBufCodecs.LONG, InvokeInteraction::runtimeId,
            LinkId.STREAM_CODEC, InvokeInteraction::link,
            ByteBufCodecs.INT, InvokeInteraction::x,
            ByteBufCodecs.INT, InvokeInteraction::y
        ) { runtimeId, link, x, y ->
            InvokeInteraction(runtimeId, link, x, y)
        }

    }

    override fun type(): CustomPacketPayload.Type<InvokeInteraction> = TYPE

}
