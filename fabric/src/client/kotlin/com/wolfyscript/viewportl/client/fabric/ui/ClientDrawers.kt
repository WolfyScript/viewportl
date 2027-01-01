package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.client.fabric.ui.graphics.BackgroundDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.ItemDisplayDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.PlayerFaceDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.ScrollbarDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.SlotInputDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.SliderDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.TextDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.TextFieldContentDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.TextureDrawer
import com.wolfyscript.viewportl.client.fabric.ui.graphics.TooltipDrawer
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.ui.modifier.*

/**
 * Registers the built-in client drawers for the visual modifier nodes of the api module
 * (texture, item display and text) in the `client_drawers` registry.
 *
 * Must be called once after scafall is ready (i.e. after the viewportl registries have been
 * initialized), e.g. from the client mod initializer when the client becomes available.
 * Third-party drawers can be registered the same way.
 */
object ClientDrawers {

    private var registered = false
    private var registry: Registry<ClientDrawerType<*, *>>? = null

    fun registerAll() {
        if (registered) {
            return
        }
        registered = true

        registry = ViewportlRegistryTypes.clientDrawers.resolveOrThrow()
        registry!!.register(ClientDrawerKeys.texture, TextureDrawer)
        registry!!.register(ClientDrawerKeys.background, BackgroundDrawer)
        registry!!.register(ClientDrawerKeys.itemDisplay, ItemDisplayDrawer)
        registry!!.register(ClientDrawerKeys.text, TextDrawer)
        registry!!.register(ClientDrawerKeys.slotInput, SlotInputDrawer)
        registry!!.register(ClientDrawerKeys.scrollbar, ScrollbarDrawer)
        registry!!.register(ClientDrawerKeys.textInput, TextFieldContentDrawer)
        registry!!.register(ClientDrawerKeys.tooltip, TooltipDrawer)
        registry!!.register(ClientDrawerKeys.slider, SliderDrawer)
        registry!!.register(ClientDrawerKeys.playerFace, PlayerFaceDrawer)
    }

    /**
     * Returns the drawer registered under the given [key], or `null` if no drawer is
     * registered (yet).
     */
    fun drawerFor(key: Key): ClientDrawerType<*, *>? {
        return registry?.get(key)
    }

}