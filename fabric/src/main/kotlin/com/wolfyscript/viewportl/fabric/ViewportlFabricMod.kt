package com.wolfyscript.viewportl.fabric

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.loader.module.StandaloneInternalBootstrap
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.common.commands.ViewportlCommands
import com.wolfyscript.viewportl.network.CustomUIPayloads
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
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

        ServerLifecycleEvents.SERVER_STARTING.register { mcServer ->
            logger.info("[Viewportl] Server starting")

            ScafallProvider.whenReady {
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