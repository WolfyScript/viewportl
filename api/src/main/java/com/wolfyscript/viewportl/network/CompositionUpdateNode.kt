package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.LayoutNode
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Updates the content of a node that is already known to the client.
 *
 * Sent when a (reused) node's content changes across compositions — e.g. its modifiers
 * or measure policy changed. Carries the flat content (id, modifiers, measure policy)
 * via [LayoutNode.FLAT_STREAM_CODEC]; the client replaces the stored content of the
 * node with the given id without touching its position in the tree.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the composition
 * @param node the new flat content of the node
 */
class CompositionUpdateNode(
    val runtimeId: Long,
    val node: LayoutNode
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionUpdateNode> = createViewportlCustomPacketPayloadType("compose/update_node")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionUpdateNode> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionUpdateNode::runtimeId,
            LayoutNode.FLAT_STREAM_CODEC, CompositionUpdateNode::node
        ) { runtimeId, node ->
            CompositionUpdateNode(runtimeId, node)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionUpdateNode> = TYPE

}
