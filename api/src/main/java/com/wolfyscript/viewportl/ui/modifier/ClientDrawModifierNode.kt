package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key

/**
 * Marker interface for [ModifierNode]s that can be rendered by a client-side drawer.
 *
 * Implementations expose the registry key of the [ClientDrawerType] responsible for
 * drawing this modifier. The client looks up the drawer in the `client_drawers`
 * registry (see [com.wolfyscript.viewportl.registry.ViewportlRegistryTypes.clientDrawers])
 * and passes the pre-calculated [DrawBounds] to it.
 */
interface ClientDrawModifierNode : ModifierNode {

    /**
     * The key of the [ClientDrawerType] responsible for rendering this modifier.
     */
    val drawerKey: Key

}