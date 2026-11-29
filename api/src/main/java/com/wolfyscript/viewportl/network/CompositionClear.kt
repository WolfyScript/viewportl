package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Clears the synced composition of the given runtime on the client: the client drops
 * its node registry and composition root for that runtime.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] whose composition is cleared
 */
class CompositionClear(
    val runtimeId: Long,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionClear> = createViewportlCustomPacketPayloadType("compose/clear")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionClear> = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CompositionClear::runtimeId
        ) { runtimeId ->
            CompositionClear(runtimeId)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionClear> = TYPE

}
