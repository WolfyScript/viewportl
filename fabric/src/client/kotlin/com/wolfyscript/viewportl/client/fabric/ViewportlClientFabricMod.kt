package com.wolfyscript.viewportl.client.fabric

import com.wolfyscript.scafall.client.ScafallClient
import com.wolfyscript.scafall.loader.module.StandaloneInternalBootstrap
import com.wolfyscript.viewportl.client.ViewportlClient
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawers
import com.wolfyscript.viewportl.client.fabric.ui.ClientSyncReceivers
import com.wolfyscript.viewportl.client.fabric.ui.ViewportlClientUIScreen
import com.wolfyscript.viewportl.network.CustomUIPayloads
import com.wolfyscript.viewportl.runtime.slot.ViewportlUIMenu
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.minecraft.client.core.registries.BuiltInClientRegistries
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.core.Registry
import net.minecraft.resources.Identifier

class ViewportlClientFabricMod : ClientModInitializer {

    private val bootstrap = object : StandaloneInternalBootstrap<ViewportlClient>(
        ViewportlClient,
        ViewportlClient::class.java,
        javaClass.classLoader
    ) {}

    override fun onInitializeClient() {
        CustomUIPayloads.registerClientBound()
        ClientSyncReceivers.register()

        Registry.register(
            BuiltInClientRegistries.MENU_SCREEN,
            Identifier.fromNamespaceAndPath("viewportl", "custom_ui"),
            MenuScreens.ScreenConstructor<ViewportlUIMenu, ViewportlClientUIScreen> { menu, inventory, _ ->
                val manager = (ViewportlClient.get() as ViewportlClientFabric).runtimeManager
                val runtime = manager.activeRuntime?.let {  manager.getRuntime(it) }
                runtime?.currentView?.let {
                    ViewportlClientUIScreen(it, inventory, menu)
                } ?: throw IllegalStateException("ViewportlClientFabric could not be initialized.")
            })

        ClientLifecycleEvents.CLIENT_STARTED.register { mcClient ->
            ScafallClient.whenReady { client ->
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
