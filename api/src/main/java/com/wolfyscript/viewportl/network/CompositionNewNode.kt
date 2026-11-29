package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.LayoutNode
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Announces a new node to the client: sends the flat content of the node (id, modifiers,
 * measure policy) via [LayoutNode.FLAT_STREAM_CODEC] exactly once.
 *
 * The node is detached: it has no parent and no children. Attaching it to its parent
 * happens later via a [CompositionInsertNode] that references it by id.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the composition
 * @param node the flat content of the new node
 */
class CompositionNewNode(
    val runtimeId: Long,
    val node: LayoutNode
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionNewNode> = createViewportlCustomPacketPayloadType("compose/new_node")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionNewNode> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionNewNode::runtimeId,
            LayoutNode.FLAT_STREAM_CODEC, CompositionNewNode::node
        ) { runtimeId, node ->
            CompositionNewNode(runtimeId, node)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionNewNode> = TYPE

}
