package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Sends over all of the collected instructions from the completed composition.
 *
 * This gives up a slower initial response (when sending each instruction separate)
 * for a faster composition on the client, as the client only needs to iterate over the batch of instructions.
 * Additionally, it mitigates possible delays between instructions that could result in an incomplete composition on the client.
 * Instead, if there are network issues then the entire composition is lost, and the batched instructions could be resent.
 *
 */
class CompositionComplete(
    val runtimeId: Long,
    val instructions: List<CompositionInstruction> = emptyList(),
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<CompositionComplete>("compose/complete")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionComplete> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionComplete::runtimeId,
            CompositionInstruction.STREAM_CODEC.apply(ByteBufCodecs.list()), CompositionComplete::instructions
        ) { id, instructions ->
            CompositionComplete(id, instructions)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionComplete> = TYPE
}
