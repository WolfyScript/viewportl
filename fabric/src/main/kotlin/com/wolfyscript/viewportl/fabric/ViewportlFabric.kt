package com.wolfyscript.viewportl.fabric

import com.wolfyscript.viewportl.common.CommonSharedViewportl
import com.wolfyscript.viewportl.fabric.server.FabricViewportlServer
import net.minecraft.server.MinecraftServer
import org.slf4j.Logger

class ViewportlFabric(val logger: Logger) : CommonSharedViewportl() {

    internal fun initServer(mcServer: MinecraftServer) {
        server = FabricViewportlServer(this, mcServer)
    }

}