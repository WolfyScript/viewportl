package com.wolfyscript.viewportl.spigot

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.ViewportlServer
import com.wolfyscript.viewportl.common.commands.ViewportlCommands
import com.wolfyscript.viewportl.gui.factories.ServerUIFactory
import com.wolfyscript.viewportl.runtime.ServerUIRuntimeManager
import com.wolfyscript.viewportl.spigot.gui.factories.SpigotServerUIFactory
import com.wolfyscript.viewportl.spigotlike.gui.inventoryui.interaction.InventoryUIListener
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin

class SpigotViewportlServer(val viewportl: Viewportl, val plugin: Plugin) : ViewportlServer {

    override val uiFactory: ServerUIFactory = SpigotServerUIFactory(plugin)
    override val guiManager: ServerUIRuntimeManager = ServerUIRuntimeManager.create(viewportl)

    override fun onLoad() {
        Bukkit.getPluginManager().registerEvents(InventoryUIListener(), plugin)

        ScafallProvider.get().server?.minecraftServer?.commands?.dispatcher?.let {
            ViewportlCommands.register(it)
        }
    }

    override fun onUnload() {

    }


}