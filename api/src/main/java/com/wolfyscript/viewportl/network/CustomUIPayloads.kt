package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Registers all custom UI payload types with the [PayloadTypeRegistry].
 *
 * Payload types must be registered on both the client and the server, before any
 * payloads of that type are sent or received.
 */
object CustomUIPayloads {

    private var registered = false

    fun ensureRegistered() {
        if (registered) {
            return
        }
        registered = true
    }

    fun registerServerBound() {
        PayloadTypeRegistry.serverboundPlay().apply {
            register(CustomUIClose.TYPE, CustomUIClose.STREAM_CODEC)
            register(InvokeInteraction.TYPE, InvokeInteraction.STREAM_CODEC)
        }
    }

    fun registerClientBound() {
        PayloadTypeRegistry.clientboundPlay().apply {
            // Modifiers (single source of truth: Viewportl modifier registry)
            for ((key, value) in ViewportlRegistryTypes.modifiers.resolveOrThrow().entrySet()) {
                if (key == null) continue
                @Suppress("UNCHECKED_CAST")
                val codec = value.streamCodec as StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>? ?: continue
                register(CustomPacketPayload.Type(key.toMc()), codec)
            }

            // UI Lifecycle
            register(OpenCustomUI.TYPE, OpenCustomUI.CODEC)
            register(CloseCustomUI.TYPE, CloseCustomUI.STREAM_CODEC)
            register(CompositionViewProperties.TYPE, CompositionViewProperties.STREAM_CODEC)

            // Compose node tree sync
            register(CompositionInit.TYPE, CompositionInit.STREAM_CODEC)
            register(CompositionNewNode.TYPE, CompositionNewNode.STREAM_CODEC)
            register(CompositionUpdateNode.TYPE, CompositionUpdateNode.STREAM_CODEC)
            register(CompositionInsertNode.TYPE, CompositionInsertNode.STREAM_CODEC)
            register(CompositionRemoveNodes.TYPE, CompositionRemoveNodes.STREAM_CODEC)
            register(CompositionMoveNodes.TYPE, CompositionMoveNodes.STREAM_CODEC)
            register(CompositionClear.TYPE, CompositionClear.STREAM_CODEC)
        }
    }

}
