package com.wolfyscript.viewportl.client.fabric

import com.wolfyscript.scafall.client.ScafallClientProvider
import com.wolfyscript.scafall.loader.module.StandaloneInternalBootstrap
import com.wolfyscript.viewportl.client.ViewportlClient
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawers
import com.wolfyscript.viewportl.client.fabric.ui.ClientSyncReceivers
import com.wolfyscript.viewportl.network.CustomUIPayloads
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents

class ViewportlClientFabricMod : ClientModInitializer {

    private val bootstrap = object : StandaloneInternalBootstrap<ViewportlClient>(
        ViewportlClient,
        ViewportlClient::class.java,
        javaClass.classLoader
    ){}

    override fun onInitializeClient() {
        CustomUIPayloads.registerClientBound()
        ClientSyncReceivers.register()

        ClientLifecycleEvents.CLIENT_STARTED.register { mcClient ->
            ScafallClientProvider.whenReady { client ->
                bootstrap.loadModule {
                    ViewportlClientFabric(mcClient)
                }
                ClientDrawers.registerAll()
            }
        }

    }

    private fun client(): ViewportlClientFabric? {
        return ViewportlClient.get() as? ViewportlClientFabric
    }

}
