package com.wolfyscript.viewportl.client.runtime

import com.wolfyscript.viewportl.client.ui.modifier.ClientModifierFactory
import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.UIRuntime
import com.wolfyscript.viewportl.runtime.ViewBackend
import com.wolfyscript.viewportl.ui.modifier.ModifierFactory

/**
 * Represents a client-side backend for views that are received from the server's [com.wolfyscript.viewportl.runtime.ServerComposeViewBackend].
 * It manages the layout and renders the UI to the associated screen.
 */
class ClientRemoteViewBackend : ViewBackend {

    override val modifierFactory: ModifierFactory = ClientModifierFactory

    override fun onInit(
        runtime: UIRuntime,
        view: ComposedView,
    ) {

    }

    override fun onOpen(
        runtime: UIRuntime,
        view: ComposedView,
    ) {

    }

    override fun onDispose(
        runtime: UIRuntime,
        view: ComposedView,
    ) {

    }

}