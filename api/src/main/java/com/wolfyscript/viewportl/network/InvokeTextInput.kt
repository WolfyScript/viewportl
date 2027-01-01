package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.modifier.TextInputModifier
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Reports the updated text value to the server.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the input belongs to
 * @param nodeId the id of the focused text-field node
 * @param op one of the `OP_*` constants of [TextInputModifier]'s companion
 * @param data the updated text
 */
class InvokeTextInput(
    val runtimeId: Long,
    val nodeId: Long,
    val op: Int,
    val data: String,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<InvokeTextInput> = createViewportlCustomPacketPayloadType("invoke_text_input")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, InvokeTextInput> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, InvokeTextInput::runtimeId,
            ByteBufCodecs.VAR_LONG, InvokeTextInput::nodeId,
            ByteBufCodecs.VAR_INT, InvokeTextInput::op,
            ByteBufCodecs.STRING_UTF8, InvokeTextInput::data,
        ) { runtimeId, nodeId, op, data ->
            InvokeTextInput(runtimeId, nodeId, op, data)
        }

    }

    override fun type(): CustomPacketPayload.Type<InvokeTextInput> = TYPE

}