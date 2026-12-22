package com.wolfyscript.viewportl.fabric

import com.wolfyscript.scafall.Scafall
import com.wolfyscript.scafall.loader.module.StandaloneInternalBootstrap
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.common.commands.ViewportlCommands
import com.wolfyscript.viewportl.network.CustomUIPayloads
import com.wolfyscript.viewportl.runtime.slot.ViewportlUIMenu
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

class ViewportlFabricMod : ModInitializer {

    private val bootstrap =
        object : StandaloneInternalBootstrap<Viewportl>(Viewportl, Viewportl::class.java, javaClass.classLoader) {}
    private val logger = LoggerFactory.getLogger(javaClass)

    internal var viewportl: ViewportlFabric = bootstrap.loadModule {
        ViewportlFabric(logger)
    }

    override fun onInitialize() {
        // Custom payload types must be registered on both sides before any payload is sent or received
        CustomUIPayloads.registerServerBound(viewportl)

        Registry.register(BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath("viewportl", "custom_ui"), ViewportlUIMenu.SLOT_MENU_TYPE)

        ServerLifecycleEvents.SERVER_STARTING.register { mcServer ->
            logger.info("[Viewportl] Server starting")

            Scafall.whenReady {
                it.onServerAvailable {
                    logger.info("[Viewportl] Init viewportl server...")
                    viewportl.initServer(mcServer)
                    viewportl.server?.onLoad()
                }
            }

        }

        CommandRegistrationCallback.EVENT.register { dispatcher, context, selection ->
            ViewportlCommands.register(dispatcher)
        }

        ServerLifecycleEvents.SERVER_STOPPED.register { server ->

            viewportl.server?.onUnload()
        }

    }

}