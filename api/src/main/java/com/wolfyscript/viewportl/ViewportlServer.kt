package com.wolfyscript.viewportl

import com.wolfyscript.scafall.loader.module.Server
import com.wolfyscript.viewportl.gui.factories.ServerUIFactory
import com.wolfyscript.viewportl.runtime.ServerUIRuntimeManager

interface ViewportlServer : Server {

    val guiManager: ServerUIRuntimeManager

    val uiFactory: ServerUIFactory

}