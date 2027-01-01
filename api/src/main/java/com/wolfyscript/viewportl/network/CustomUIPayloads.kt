package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.runtime.ComposedView
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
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

    fun registerServerBound(viewportl: Viewportl) {
        // Runs on the logical server before any player can connect

        PayloadTypeRegistry.serverboundPlay().apply {
            register(CustomUIClose.TYPE, CustomUIClose.STREAM_CODEC)
            register(InvokeInteraction.TYPE, InvokeInteraction.STREAM_CODEC)
            register(InvokeScroll.TYPE, InvokeScroll.STREAM_CODEC)
            register(InvokeTextInput.TYPE, InvokeTextInput.STREAM_CODEC)
            register(InvokeDrag.TYPE, InvokeDrag.STREAM_CODEC)
            register(ComposePhaseStart.TYPE, ComposePhaseStart.STREAM_CODEC)
        }

        // The client hit-tests its synced composition locally and reports the clicked
        // node and clickable index; the server resolves them against its model tree
        // and invokes the associated callback
        ServerPlayNetworking.registerGlobalReceiver(InvokeInteraction.TYPE) { payload, context ->
            val player = context.player()
            val runtime = viewportl.server?.guiManager?.getPlayerRuntime(player.uuid)?.activeRuntime
                ?: return@registerGlobalReceiver
            if (payload.runtimeId != runtime.id) {
                return@registerGlobalReceiver
            }
            val view = runtime.views[player.uuid] as? ComposedView
                ?: return@registerGlobalReceiver
            view.handleInteraction(payload.nodeId, payload.clickableIndex, payload.x, payload.y)
        }

        // TODO: Create client-side scroll state, no need to have it on the server
        ServerPlayNetworking.registerGlobalReceiver(InvokeScroll.TYPE) { payload, context ->
            val player = context.player()
            val runtime = viewportl.server?.guiManager?.getPlayerRuntime(player.uuid)?.activeRuntime
                ?: return@registerGlobalReceiver
            if (payload.runtimeId != runtime.id) {
                return@registerGlobalReceiver
            }
            val view = runtime.views[player.uuid] as? ComposedView
                ?: return@registerGlobalReceiver
            view.handleScroll(payload.nodeId, payload.amount)
        }

        ServerPlayNetworking.registerGlobalReceiver(InvokeTextInput.TYPE) { payload, context ->
            val player = context.player()
            val runtime = viewportl.server?.guiManager?.getPlayerRuntime(player.uuid)?.activeRuntime
                ?: return@registerGlobalReceiver
            if (payload.runtimeId != runtime.id) {
                return@registerGlobalReceiver
            }
            val view = runtime.views[player.uuid] as? ComposedView
                ?: return@registerGlobalReceiver
            view.handleTextInput(payload.nodeId, payload.op, payload.data)
        }

        ServerPlayNetworking.registerGlobalReceiver(InvokeDrag.TYPE) { payload, context ->
            val player = context.player()
            val runtime = viewportl.server?.guiManager?.getPlayerRuntime(player.uuid)?.activeRuntime
                ?: return@registerGlobalReceiver
            if (payload.runtimeId != runtime.id) {
                return@registerGlobalReceiver
            }
            val view = runtime.views[player.uuid] as? ComposedView
                ?: return@registerGlobalReceiver
            view.handleDrag(payload.nodeId, payload.x)
        }

        ServerPlayNetworking.registerGlobalReceiver(ComposePhaseStart.TYPE) { payload, context ->
            val player = context.player()
            val runtime = viewportl.server?.guiManager?.getPlayerRuntime(player.uuid)?.activeRuntime
                ?: return@registerGlobalReceiver
            val view = runtime.views[player.uuid] as? ComposedView
                ?: return@registerGlobalReceiver

            // TODO: rework system. ignore for now
        }

        // v1: the client closes its own screen; the server keeps the runtime's state
        ServerPlayNetworking.registerGlobalReceiver(CustomUIClose.TYPE) { payload, context ->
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
//            register(CompositionNewNode.TYPE, CompositionNewNode.STREAM_CODEC)
            register(CompositionUpdateNode.TYPE, CompositionUpdateNode.STREAM_CODEC)
//            register(CompositionInsertNode.TYPE, CompositionInsertNode.STREAM_CODEC)
//            register(CompositionRemoveNodes.TYPE, CompositionRemoveNodes.STREAM_CODEC)
//            register(CompositionMoveNodes.TYPE, CompositionMoveNodes.STREAM_CODEC)
            register(CompositionClear.TYPE, CompositionClear.STREAM_CODEC)
            register(CompositionBegin.TYPE, CompositionBegin.STREAM_CODEC)
            register(CompositionComplete.TYPE, CompositionComplete.STREAM_CODEC)

            register(ValueUpdate.TYPE, ValueUpdate.STREAM_CODEC)
        }
    }

}
