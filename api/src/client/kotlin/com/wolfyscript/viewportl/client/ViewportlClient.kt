package com.wolfyscript.viewportl.client

import com.wolfyscript.scafall.client.loader.Client
import com.wolfyscript.scafall.loader.AbstractInstanceProvider
import com.wolfyscript.scafall.loader.module.Module
import com.wolfyscript.viewportl.client.ui.modifier.ClientTextInputModifierNodeImpl
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory
import com.wolfyscript.viewportl.ui.modifier.TextInputModifier

interface ViewportlClient : Module, Client {

    companion object : AbstractInstanceProvider<ViewportlClient>()

    val uiFactory: ClientUIFactory

    override fun onInit() {
        TextInputModifier.clientNodeFactory = ClientTextInputModifierNodeImpl::create
    }

    override fun onLoad() { }

    override fun onUnload() { }

}