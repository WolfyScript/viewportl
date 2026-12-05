package com.wolfyscript.viewportl.client

import com.wolfyscript.scafall.loader.module.Client
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory

interface ViewportlClient : Client {

    val uiFactory: ClientUIFactory

}