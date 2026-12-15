package com.wolfyscript.viewportl.client

import com.wolfyscript.scafall.client.loader.Client
import com.wolfyscript.scafall.loader.AbstractInstanceProvider
import com.wolfyscript.scafall.loader.module.Module
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory

interface ViewportlClient : Module, Client {

    companion object : AbstractInstanceProvider<ViewportlClient>()

    val uiFactory: ClientUIFactory

    override fun onLoad() { }

    override fun onUnload() { }

}