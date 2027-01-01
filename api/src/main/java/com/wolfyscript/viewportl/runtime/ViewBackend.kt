package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.gui.interaction.InteractionHandler
import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.network.CompositionSync
import com.wolfyscript.viewportl.ui.CompositeNodeApplier
import com.wolfyscript.viewportl.ui.ModelNodeApplier
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.modifier.ModifierFactory
import com.wolfyscript.viewportl.ui.modifier.ServerModifierFactory

/**
 * The backend of the view that defines how the view is managed and rendered.
 */
interface ViewBackend {

    val modifierFactory: ModifierFactory

    fun onInit(runtime: UIRuntime, view: ComposedView)

    fun onOpen(runtime: UIRuntime, view: ComposedView)

    fun onDispose(runtime: UIRuntime, view: ComposedView)

}

/**
 * Backend that composes the specified content and both holds and manages the state of the composition.
 */
interface ComposingViewBackend : ViewBackend {

    /**
     * The content that gets composed into the layout tree.
     */
    val content: @Composable () -> Unit

    /**
     * Supplies the view's [CompositeNodeApplier], which owns the model tree
     * ([ModelNodeApplier][com.wolfyscript.viewportl.ui.ModelNodeApplier]) and, the optional
     * sync [com.wolfyscript.viewportl.network.CompositionSync] that forwards every operation to the viewer's client.
     */
    val nodeApplierSupplier: (root: Node, view: ComposedView) -> CompositeNodeApplier

}

/**
 * Represents the server-side backend for views that are composed, laid out, and rendered into a server-side managed slot-based inventory.
 */
class ServerInventoryViewBackend(
    val initialInventoryViewType: InventoryViewType,
    override val content: @Composable () -> Unit,
    val renderer: Renderer<*>,
    val interactionHandler: InteractionHandler<*>
) : ComposingViewBackend {

    override val modifierFactory: ModifierFactory = ServerModifierFactory

    override val nodeApplierSupplier: (root: Node, view: ComposedView) -> CompositeNodeApplier =
        { root, view ->
            CompositeNodeApplier(root, model = ModelNodeApplier(root))
        }

    override fun onInit(runtime: UIRuntime, view: ComposedView) {
        interactionHandler.init(runtime)
    }

    override fun onOpen(runtime: UIRuntime, view: ComposedView) {
        interactionHandler.onViewOpened(view)
    }

    override fun onDispose(runtime: UIRuntime, view: ComposedView) {
        renderer.onViewClosed(runtime, view)
        interactionHandler.dispose()
    }

}

/**
 * Represents the server-side backend for views that are composed on the server and send to the client.
 * The [com.wolfyscript.viewportl.client.runtime.ClientRemoteViewBackend] then receives the composition, handles the layout and the rendering.
 */
class ServerComposeViewBackend(
    override val content: @Composable () -> Unit,
) : ComposingViewBackend {

    override val modifierFactory: ModifierFactory = ServerModifierFactory

    override val nodeApplierSupplier: (root: Node, view: ComposedView) -> CompositeNodeApplier =
        { root, view ->
            CompositeNodeApplier(root, model = ModelNodeApplier(root), sync = CompositionSync(view))
        }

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

