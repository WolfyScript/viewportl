package com.wolfyscript.viewportl.client.fabric

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.fabric.ViewportlFabric
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawers
import com.wolfyscript.viewportl.client.fabric.ui.ClientSyncReceivers
import com.wolfyscript.viewportl.network.CustomUIPayloads
import com.wolfyscript.viewportl.viewportl
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents

class ViewportlClientFabricMod : ClientModInitializer {

    override fun onInitializeClient() {
        CustomUIPayloads.registerClientBound()
        ClientSyncReceivers.register()

        ClientLifecycleEvents.CLIENT_STARTED.register { mcClient ->
            ScafallProvider.whenReady { scafall ->
                scafall.onClientAvailable {
                    (scafall.viewportl as ViewportlFabric).initClient(ViewportlClientFabric(mcClient))
                    ClientDrawers.registerAll()
                }
            }
        }

    }

    private fun client(): ViewportlClientFabric? {
        return (ScafallProvider.get().viewportl as? ViewportlFabric)?.client as? ViewportlClientFabric
    }

}
