package com.wolfyscript.viewportl.network

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: The client closed its custom UI (e.g. by pressing ESC).
 *
 * The server keeps the runtime's state, so that reopening the UI shows the same content again.
 *
 * @param viewId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns this UI
 */
data class CustomUIClose(
    val viewId: Long,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<CustomUIClose> = TYPE

    companion object {
        val TYPE: CustomPacketPayload.Type<CustomUIClose> = createViewportlCustomPacketPayloadType("custom_ui_close")

        val STREAM_CODEC: StreamCodec<FriendlyByteBuf, CustomUIClose> = StreamCodec.composite(
            ByteBufCodecs.LONG, CustomUIClose::viewId
        ) { viewId ->
            CustomUIClose(viewId)
        }
    }
}
