package com.wolfyscript.viewportl.client.runtime

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.client.ui.modifier.ClientModifierFactory
import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.ComposingViewBackend
import com.wolfyscript.viewportl.runtime.UIRuntime
import com.wolfyscript.viewportl.ui.CompositeNodeApplier
import com.wolfyscript.viewportl.ui.ModelNodeApplier
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.modifier.ModifierFactory

/**
 * Represents a client-side backend for views that are fully managed on the client-side.
 * The composition, layout, and rendering happens on the client and works without a server.
 */
class ClientLocalViewBackend(
    override val content: @Composable () -> Unit,
) : ComposingViewBackend {

    override val modifierFactory: ModifierFactory = ClientModifierFactory

    override val nodeApplierSupplier: (root: Node, view: ComposedView) -> CompositeNodeApplier =
        { root, view ->
            CompositeNodeApplier(root, model = ModelNodeApplier(root))
        }

    override fun onInit(
        runtime: UIRuntime,
        view: ComposedView,
    ) {
        TODO("Not yet implemented")
    }

    override fun onOpen(
        runtime: UIRuntime,
        view: ComposedView,
    ) {
        TODO("Not yet implemented")
    }

    override fun onDispose(
        runtime: UIRuntime,
        view: ComposedView,
    ) {
        TODO("Not yet implemented")
    }

}