package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Initializes the composition on the Client with a new root node.
 *
 * Carries the flat content of the root node (id, modifiers, measure policy).
 * The root has no parent, so no child structure is encoded here.
 * Children of the root are delivered afterwards as [CompositionNewNode]
 * and [CompositionInsertNode] pairs.
 *
 * The client registers the root node under its id and keeps it as the composition root,
 * so that further payloads can insert node subtrees.
 */
class CompositionInit(
    val runtimeId: Long,
    val rootNode: LayoutNodeProperties
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionInit> = createViewportlCustomPacketPayloadType("compose/init")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionInit> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionInit::runtimeId,
            LayoutNodeProperties.STREAM_CODEC, CompositionInit::rootNode
        ) { runtimeId, root ->
            CompositionInit(runtimeId, root)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionInit> = TYPE

}
