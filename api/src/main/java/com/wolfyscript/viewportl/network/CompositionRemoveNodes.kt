package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Removes a range of child nodes from a parent node (referenced by its id).
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the composition
 * @param currentNode the id of the parent node the children are removed from
 * @param index the position to start removing from
 * @param count the number of children to remove
 */
class CompositionRemoveNodes(
    val currentNode: Long,
    val index: Int,
    val count: Int
) : CustomPacketPayload, CompositionInstruction {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionRemoveNodes> = createViewportlCustomPacketPayloadType("compose/remove")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionRemoveNodes> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionRemoveNodes::currentNode,
            ByteBufCodecs.VAR_INT, CompositionRemoveNodes::index,
            ByteBufCodecs.VAR_INT, CompositionRemoveNodes::count,
        ) { currentNode, index, count ->
            CompositionRemoveNodes(currentNode, index, count)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionRemoveNodes> = TYPE

    override val compositionType: CompositionInstruction.Type = CompositionInstruction.Type.REMOVE

}
