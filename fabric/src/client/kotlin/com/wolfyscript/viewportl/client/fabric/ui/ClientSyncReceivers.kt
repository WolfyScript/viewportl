package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.fabric.ViewportlFabric
import com.wolfyscript.viewportl.client.fabric.ViewportlClientFabric
import com.wolfyscript.viewportl.network.CloseCustomUI
import com.wolfyscript.viewportl.network.CompositionBegin
import com.wolfyscript.viewportl.network.CompositionClear
import com.wolfyscript.viewportl.network.CompositionComplete
import com.wolfyscript.viewportl.network.CompositionInit
import com.wolfyscript.viewportl.network.CompositionInsertNode
import com.wolfyscript.viewportl.network.CompositionMoveNodes
import com.wolfyscript.viewportl.network.CompositionNewNode
import com.wolfyscript.viewportl.network.CompositionRemoveNodes
import com.wolfyscript.viewportl.network.CompositionUpdateNode
import com.wolfyscript.viewportl.network.CompositionViewProperties
import com.wolfyscript.viewportl.network.OpenCustomUI
import com.wolfyscript.viewportl.network.ValueSyncReady
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.viewportl
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft

/**
 * Routes the composition sync payloads to the per-runtime [ClientRemoteView]s.
 *
 * The server carries the owning runtime's id in every payload, so each runtime's
 * node tree is isolated from the others (a client can hold several runtimes at
 * once, e.g. for different servers' UIs).
 *
 * Threading (MC 26.3): payloads are **decoded on the network thread** at packet-read
 * time, but the **handlers run on the game thread** - the vanilla listener re-queues
 * every packet through the game-thread-bound `PacketProcessor`. The queue is drained
 * in FIFO order, so each view's tree is still mutated in the same order the server
 * sent it. The [ClientRemoteView] serializes tree access with its own lock.
 *
 * This split is why [ValueUpdate] (decoded on the network thread) needs its codecs
 * registered causally: the [CompositionComplete] handler acks with
 * [ValueSyncReady][com.wolfyscript.viewportl.network.ValueSyncReady] only after all codecs
 * of the batch are registered, and the server sends values only after that ack.
 *
 * **Desync safety net**: payloads referencing an unknown runtime or node id are
 * logged and dropped inside the [ClientRemoteView] instead of crashing. (Requesting a
 * resync would require a serverbound payload type, which is not defined yet.)
 */
object ClientSyncReceivers {

    fun register() {
        ClientPlayNetworking.registerGlobalReceiver(CompositionInit.TYPE) { payload, _ ->
            val runtime = client()?.runtimeManager?.getOrCreateRuntime(payload.runtimeId)
            runtime?.currentView?.handleInit(payload.rootNode)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionNewNode.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleNewNode(payload.node)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionUpdateNode.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleUpdateNode(payload.node)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionInsertNode.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleInsertNode(payload.parentNode, payload.index, payload.childId)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionRemoveNodes.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleRemoveNodes(payload.currentNode, payload.index, payload.count)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionMoveNodes.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleMoveNodes(payload.currentNode, payload.from, payload.to, payload.count)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionClear.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleClear()
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionViewProperties.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleProperties(payload)
        }
        ClientPlayNetworking.registerGlobalReceiver(ValueUpdate.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleValueUpdate(payload)
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionComplete.TYPE) { payload, _ ->
            val remoteView = view(payload.runtimeId) ?: return@registerGlobalReceiver
            remoteView.handleCompositionComplete()
            // This handler runs on the game thread, after all composition payloads of the
            // batch were handled - all value codecs are registered by now. Ack so the
            // server may send ValueUpdate, which is decoded on the network thread.
            ClientPlayNetworking.send(ValueSyncReady(payload.runtimeId))
        }
        ClientPlayNetworking.registerGlobalReceiver(CompositionBegin.TYPE) { payload, _ ->
            view(payload.runtimeId)?.handleCompositionBegin()
        }

        ClientPlayNetworking.registerGlobalReceiver(OpenCustomUI.TYPE) { payload, _ ->
            val manager = client()?.runtimeManager ?: return@registerGlobalReceiver
            val runtime = manager.getOrCreateRuntime(payload.runtimeId)
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return@registerGlobalReceiver

            // The view is created on the network thread (no client state is touched),
            // so the tree payloads that follow can already be applied to it
            if (player.uuid !in runtime.viewers) {
                runtime.addViewer(player.uuid)
            }
            val view = runtime.views[player.uuid] as? ClientRemoteView ?: return@registerGlobalReceiver

            // Opening the screen must happen on the client thread
            mc.execute {
                if (mc.gui.screen() !is ClientCustomUIScreen) {
                    mc.gui.setScreen(ClientCustomUIScreen(view))
                }
            }
        }

        ClientPlayNetworking.registerGlobalReceiver(CloseCustomUI.TYPE) { payload, _ ->
            val manager = client()?.runtimeManager ?: return@registerGlobalReceiver
            val mc = Minecraft.getInstance()
            mc.execute {
                if (mc.gui.screen() is ClientCustomUIScreen) {
                    mc.gui.setScreen(null)
                }
            }
            manager.removeRuntime(payload.viewId)
        }
    }

    private fun view(runtimeId: Long): ClientRemoteView? {
        return client()?.runtimeManager?.getRuntime(runtimeId)?.currentView
    }

    private fun client(): ViewportlClientFabric? {
        return (ScafallProvider.get().viewportl as? ViewportlFabric)?.client as? ViewportlClientFabric
    }

}
