package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.ViewProperties
import kotlinx.coroutines.CoroutineScope
import java.util.UUID

/**
 * Holds the composition of the UI and other properties of the viewport (such as title, background, etc.).
 *
 * Both the server and the client implement this interface:
 * - Server views run a local Compose composition ([ComposedView]) that builds the node tree,
 * - Client views are driven by payloads received from the server.
 */
interface View : CoroutineScope {

    val runtime: UIRuntime

    val viewer: UUID

    val root: Node

    val backend: ViewBackend

    /**
     * The current active properties of this view, such as dimensions of the viewport, or title.
     */
    val properties: ViewProperties

    /**
     * Opens this view, starting the composition (or, on clients, the local update loop).
     */
    fun open()

    /**
     * Closes this view, releasing its composition and resources.
     */
    fun close()

    fun <T: Any> resolveValueProvider(slot: SyncSlot<T>): ValueProvider<T>

}
