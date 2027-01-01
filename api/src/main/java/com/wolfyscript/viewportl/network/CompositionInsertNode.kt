package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Inserts a child node (referenced by its id) into a parent node (referenced by its id).
 *
 * The parent is the node the applier is currently processing, and the child must already
 * be known to the client (its content was sent as a [CompositionNewNode]).
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the composition
 * @param parentNode the id of the parent node
 * @param index the position the child is inserted at
 * @param childId the id of the child node
 */
class CompositionInsertNode(
    val parentNode: Long,
    val index: Int,
    val childId: Long,
) : CustomPacketPayload, CompositionInstruction {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionInsertNode> = createViewportlCustomPacketPayloadType("compose/insert")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionInsertNode> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionInsertNode::parentNode,
            ByteBufCodecs.VAR_INT, CompositionInsertNode::index,
            ByteBufCodecs.VAR_LONG, CompositionInsertNode::childId
        ) { parentNode, index, childId ->
            CompositionInsertNode(parentNode, index, childId)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionInsertNode> = TYPE
    override val compositionType: CompositionInstruction.Type = CompositionInstruction.Type.INSERT

}
