package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Moves a range of child nodes within a parent node (referenced by its id).
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the composition
 * @param currentNode the id of the parent node the children are moved within
 * @param from the position to start selecting the children from
 * @param to the position the children are moved to
 * @param count the number of children to move
 */
class CompositionMoveNodes(
    val currentNode: Long,
    val from: Int,
    val to: Int,
    val count: Int
) : CustomPacketPayload, CompositionInstruction {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionMoveNodes> = createViewportlCustomPacketPayloadType("compose/move")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionMoveNodes> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionMoveNodes::currentNode,
            ByteBufCodecs.VAR_INT, CompositionMoveNodes::from,
            ByteBufCodecs.VAR_INT, CompositionMoveNodes::to,
            ByteBufCodecs.VAR_INT, CompositionMoveNodes::count
        ) { currentNode, from, to, count ->
            CompositionMoveNodes(currentNode, from, to, count)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionMoveNodes> = TYPE

    override val compositionType: CompositionInstruction.Type = CompositionInstruction.Type.MOVE
}
