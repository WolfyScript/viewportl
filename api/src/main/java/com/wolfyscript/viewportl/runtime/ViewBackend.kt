package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.gui.interaction.InteractionHandler
import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.ui.Node
import java.util.UUID

/**
 * The backend of the view that defines how the view is managed and rendered.
 */
interface ViewBackend {

    fun onInit(runtime: UIRuntime, view: ComposedView)

    fun onOpen(runtime: UIRuntime, view: ComposedView)

    fun onDispose(runtime: UIRuntime, view: ComposedView)

}

interface ComposingViewBackend : ViewBackend {

    val content: @Composable () -> Unit

    val nodeApplierSupplier: (root: Node, runtime: CompositionRuntime, viewer: UUID) -> AbstractApplier<Node>

}

/**
 * Represents the server-side backend for views that are composed, laid out, and rendered into a server-side managed slot-based inventory.
 */
class ServerInventoryViewBackend(
    val initialInventoryViewType: InventoryViewType,
    override val content: @Composable () -> Unit,
    val renderer: Renderer<*>,
    val interactionHandler: InteractionHandler<*>,
    override val nodeApplierSupplier: (Node, CompositionRuntime, UUID) -> AbstractApplier<Node>,
) : ComposingViewBackend {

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
 * The [ClientRemoteViewBackend] then receives the composition, handles the layout and the rendering.
 */
class ServerComposeViewBackend(
    override val content: @Composable () -> Unit,
    override val nodeApplierSupplier: (Node, CompositionRuntime, UUID) -> AbstractApplier<Node>
) : ComposingViewBackend {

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

/**
 * Represents a client-side backend for views that are received from the server's [ServerComposeViewBackend].
 * It manages the layout and renders the UI to the associated screen.
 */
class ClientRemoteViewBackend : ViewBackend {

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

/**
 * Represents a client-side backend for views that are fully managed on the client-side.
 * The composition, layout, and rendering happens on the client and works without a server.
 */
class ClientLocalViewBackend(
    override val content: @Composable () -> Unit,
    override val nodeApplierSupplier: (root: Node, runtime: CompositionRuntime, viewer: UUID) -> AbstractApplier<Node>
) : ComposingViewBackend {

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
