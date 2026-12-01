package com.wolfyscript.viewportl.fabric

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.VIEWPORTL_NAMESPACE
import com.wolfyscript.viewportl.common.commands.ViewportlCommands
import com.wolfyscript.viewportl.network.CustomUIPayloads
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import org.slf4j.LoggerFactory

class ViewportlFabricMod : ModInitializer {

    companion object {
        private var instance: ViewportlFabric? = null

        val viewportl: ViewportlFabric
            get() = instance!!

    }

    private val logger = LoggerFactory.getLogger(javaClass)
    internal var viewportl: ViewportlFabric = ViewportlFabric(logger)

    init {
        ScafallProvider.whenReady {
            it.platformManager.registerModule(Key.scafall(VIEWPORTL_NAMESPACE)) { viewportl }
            instance = viewportl
        }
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