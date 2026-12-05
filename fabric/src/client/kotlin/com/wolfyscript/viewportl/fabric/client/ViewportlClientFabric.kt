package com.wolfyscript.viewportl.fabric.client

import com.wolfyscript.viewportl.client.ViewportlClient
import com.wolfyscript.viewportl.fabric.client.ui.ClientUIManager
import com.wolfyscript.viewportl.fabric.client.ui.FabricClientUIFactory
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory
import net.minecraft.client.Minecraft

class ViewportlClientFabric(val mcClient: Minecraft) : ViewportlClient {

    override val uiFactory: ClientUIFactory = FabricClientUIFactory(this)
    internal val runtimeManager: ClientUIManager = ClientUIManager()

    override fun onLoad() {

    }

    override fun onUnload() {

    }
}