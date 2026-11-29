package com.wolfyscript.viewportl

import com.wolfyscript.scafall.loader.module.Client
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory

interface ViewportlClient : Client {

    val uiFactory: ClientUIFactory

}