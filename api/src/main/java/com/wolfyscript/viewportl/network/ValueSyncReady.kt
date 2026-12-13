package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * C2S: Sent by the client after a composition batch has been applied (i.e. after handling
 * [CompositionComplete][com.wolfyscript.viewportl.network.CompositionComplete] on the game
 * thread, at which point all value codecs of the composition are registered). Prompts the
 * server to sync pending values to this client; the server's [ValueUpdate] is only sent in
 * response, so the client's network thread always finds the codecs registered when it
 * decodes the values. This makes the codec-before-value ordering causal instead of
 * depending on thread timing.
 *
 * @param runtimeId The id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] whose composition was applied
 */
class ValueSyncReady(
    val runtimeId: Long
) : CustomPacketPayload {

    companion object {

        val TYPE = createViewportlCustomPacketPayloadType<ValueSyncReady>("compose/value_sync_ready")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ValueSyncReady> = StreamCodec.composite(
            ByteBufCodecs.LONG, ValueSyncReady::runtimeId,
        ) { id -> ValueSyncReady(id) }

    }

    override fun type(): CustomPacketPayload.Type<ValueSyncReady> = TYPE
}
