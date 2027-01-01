package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Reports that a drag input was triggered on the client (mouse pressed and/or moved
 * over a draggable node).
 *
 * The server resolves [nodeId] in the model tree of the
 * [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] [runtimeId] and applies the
 * [x] to the node's [slider modifier][com.wolfyscript.viewportl.ui.modifier.SliderModifier]
 * (see `ComposedView.handleDrag`).
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the drag belongs to
 * @param nodeId the id of the dragged node (must have a slider modifier)
 * @param x the drag position in layout units, relative to the node's left edge
 */
class InvokeDrag(
    val runtimeId: Long,
    val nodeId: Long,
    val x: Float,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<InvokeDrag> = createViewportlCustomPacketPayloadType("invoke_drag")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, InvokeDrag> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, InvokeDrag::runtimeId,
            ByteBufCodecs.VAR_LONG, InvokeDrag::nodeId,
            ByteBufCodecs.FLOAT, InvokeDrag::x
        ) { runtimeId, nodeId, x ->
            InvokeDrag(runtimeId, nodeId, x)
        }

    }

    override fun type(): CustomPacketPayload.Type<InvokeDrag> = TYPE

}