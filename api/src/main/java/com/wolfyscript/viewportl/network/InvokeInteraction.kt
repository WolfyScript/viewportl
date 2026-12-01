package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Reports that a click interaction was triggered on the client.
 *
 * The server resolves [nodeId] in the model tree of the
 * [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] [runtimeId] and invokes the
 * [clickable][com.wolfyscript.viewportl.ui.modifier.ClickableModifier] modifier at
 * [clickableIndex] of that node's modifier stack.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the interaction belongs to
 * @param nodeId the id of the clicked node
 * @param clickableIndex the index of the clicked
 *        [clickable][com.wolfyscript.viewportl.ui.modifier.ClickableModifier] modifier within the
 *        node's modifier stack (counting only clickable modifiers, in stack order)
 * @param x the x coordinate of the interaction on the client (layout units)
 * @param y the y coordinate of the interaction on the client (layout units)
 */
class InvokeInteraction(
    val runtimeId: Long,
    val nodeId: Long,
    val clickableIndex: Int,
    val x: Int,
    val y: Int,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<InvokeInteraction> = createViewportlCustomPacketPayloadType("invoke_interaction")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, InvokeInteraction> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, InvokeInteraction::runtimeId,
            ByteBufCodecs.VAR_LONG, InvokeInteraction::nodeId,
            ByteBufCodecs.INT, InvokeInteraction::clickableIndex,
            ByteBufCodecs.INT, InvokeInteraction::x,
            ByteBufCodecs.INT, InvokeInteraction::y
        ) { runtimeId, nodeId, clickableIndex, x, y ->
            InvokeInteraction(runtimeId, nodeId, clickableIndex, x, y)
        }

    }

    override fun type(): CustomPacketPayload.Type<InvokeInteraction> = TYPE

}
