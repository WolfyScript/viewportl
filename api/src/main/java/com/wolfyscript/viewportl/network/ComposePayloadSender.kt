package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.ScafallProvider
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import java.util.UUID

/**
 * Sends custom UI payloads to a specific viewer by resolving their [UUID]
 * to a connected player at send time.
 *
 * The player is looked up lazily (rather than holding a player reference)
 * so that the sender remains valid across reconnects and thread hops.
 * Sending is thread-safe: the Fabric network layer dispatches the packet
 * onto the connection's event loop if called from another thread.
 */
object ComposePayloadSender {

    fun send(viewer: UUID, payload: CustomPacketPayload) {
        ScafallProvider.get().server?.minecraftServer?.playerList
            ?.getPlayer(viewer)
            ?.let { player ->
                ServerPlayNetworking.send(player, payload)
            }
    }

}
