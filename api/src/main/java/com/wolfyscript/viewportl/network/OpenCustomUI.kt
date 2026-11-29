package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * S2C: Instructs the client to open a new custom UI view.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns this UI
 */
data class OpenCustomUI(
    val runtimeId: Long,
) : CustomPacketPayload {

    override fun type(): CustomPacketPayload.Type<OpenCustomUI> = TYPE

    companion object {
        val TYPE: CustomPacketPayload.Type<OpenCustomUI> = createViewportlCustomPacketPayloadType("open_custom_ui")

        val CODEC: StreamCodec<FriendlyByteBuf, OpenCustomUI> = StreamCodec.composite(
            ByteBufCodecs.LONG, OpenCustomUI::runtimeId
        ) { viewId ->
            OpenCustomUI(viewId)
        }
    }
}
