package com.wolfyscript.viewportl.network

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * S2C: Instructs the client to close the custom UI with the given [viewId][com.wolfyscript.viewportl.runtime.UIRuntime.id].
 */
data class CloseCustomUI(
    val viewId: Long,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<CloseCustomUI> = TYPE

    companion object {
        val TYPE: CustomPacketPayload.Type<CloseCustomUI> = createViewportlCustomPacketPayloadType("close_custom_ui")

        val STREAM_CODEC: StreamCodec<FriendlyByteBuf, CloseCustomUI> = StreamCodec.composite(
            ByteBufCodecs.LONG, CloseCustomUI::viewId
        ) { viewId ->
            CloseCustomUI(viewId)
        }
    }
}
