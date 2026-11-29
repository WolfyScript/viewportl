package com.wolfyscript.viewportl.spigot.gui.factories

import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.spigot.gui.inventorygui.rendering.SpigotInvUIRenderer
import com.wolfyscript.viewportl.spigotlike.gui.factories.SpigotLikeServerUIFactoryImpl
import org.bukkit.plugin.Plugin

class SpigotServerUIFactory(bukkitPlugin: Plugin) : SpigotLikeServerUIFactoryImpl(bukkitPlugin) {

    override fun createInventoryRenderer(): Renderer<*> {
        return SpigotInvUIRenderer()
    }

}