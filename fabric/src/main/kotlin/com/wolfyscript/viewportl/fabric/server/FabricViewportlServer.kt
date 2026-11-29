package com.wolfyscript.viewportl.fabric.server

import com.wolfyscript.viewportl.ViewportlServer
import com.wolfyscript.viewportl.fabric.ViewportlFabric
import com.wolfyscript.viewportl.fabric.server.ui.FabricServerUIFactory
import com.wolfyscript.viewportl.gui.factories.ServerUIFactory
import com.wolfyscript.viewportl.runtime.ServerUIRuntimeManager
import net.minecraft.server.MinecraftServer

class FabricViewportlServer(val viewportl: ViewportlFabric, val mcServer: MinecraftServer) : ViewportlServer {

    override val uiFactory: ServerUIFactory = FabricServerUIFactory()
    override val guiManager: ServerUIRuntimeManager = ServerUIRuntimeManager.create(viewportl)

    override fun onLoad() {


    }

    override fun onUnload() {

    }

}