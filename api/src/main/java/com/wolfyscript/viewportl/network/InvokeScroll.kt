package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Reports that a scroll input was triggered on the client.
 *
 * The server resolves [nodeId] in the model tree of the
 * [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] [runtimeId] and applies the
 * [amount] to the node's [scroll modifier][com.wolfyscript.viewportl.ui.modifier.ScrollModifier]
 * (see `ComposedView.handleScroll`).
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the scroll belongs to
 * @param nodeId the id of the scrolled node (must have a scroll modifier)
 * @param amount the scroll amount in scroll steps (like the `scrollY` delta of `mouseScrolled`;
 * positive scrolls "up", decreasing the offset)
 */
class InvokeScroll(
    val runtimeId: Long,
    val nodeId: Long,
    val amount: Float,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<InvokeScroll> = createViewportlCustomPacketPayloadType("invoke_scroll")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, InvokeScroll> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, InvokeScroll::runtimeId,
            ByteBufCodecs.VAR_LONG, InvokeScroll::nodeId,
            ByteBufCodecs.FLOAT, InvokeScroll::amount
        ) { runtimeId, nodeId, amount ->
            InvokeScroll(runtimeId, nodeId, amount)
        }

    }

    override fun type(): CustomPacketPayload.Type<InvokeScroll> = TYPE

}