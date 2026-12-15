package com.wolfyscript.viewportl.spigot

import com.wolfyscript.scafall.loader.module.StandaloneInternalBootstrap
import com.wolfyscript.viewportl.Viewportl
import org.bukkit.plugin.java.JavaPlugin

class SpigotLoaderPlugin : JavaPlugin() {

    private val bootstrap = object : StandaloneInternalBootstrap<Viewportl>(
        Viewportl,
        Viewportl::class.java,
        classLoader
    ){}
    val viewportl = bootstrap.loadModule {
        SpigotViewportl(this)
    }

    override fun onLoad() {
        viewportl.initServer()
    }

    override fun onEnable() {
        viewportl.server?.onLoad()
    }

    override fun onDisable() {
        viewportl.server?.onUnload()
    }

}