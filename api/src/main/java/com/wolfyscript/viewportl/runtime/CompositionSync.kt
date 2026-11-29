package com.wolfyscript.viewportl.runtime

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CompositionClear
import com.wolfyscript.viewportl.network.CompositionInit
import com.wolfyscript.viewportl.network.CompositionInsertNode
import com.wolfyscript.viewportl.network.CompositionNewNode
import com.wolfyscript.viewportl.network.CompositionUpdateNode
import com.wolfyscript.viewportl.network.CompositionViewProperties
import com.wolfyscript.viewportl.ui.CompositeNodeApplier
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.RemoteNodeApplier
import com.wolfyscript.viewportl.ui.ViewProperties
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent

/**
 * Syncs the composition of a [ComposedView] to its (remote) viewer.
 *
 * It is created and [activated][activate] (see [ComposedView]): the activation sends the initial composition —
 * the root content via [CompositionInit] and the full node tree as
 * [CompositionNewNode]/[CompositionInsertNode] pairs — and then attaches the view's
 * [RemoteNodeApplier][RemoteNodeApplier] to its [CompositeNodeApplier][CompositeNodeApplier]
 * so that every further composition operation is forwarded to the viewer in lockstep.
 *
 * Node content changes of already sent nodes are relayed as
 * [PayloadUpdateNode][com.wolfyscript.viewportl.network.CompositionUpdateNode] via the
 * [NodeChangeTarget] implementation.
 *
 * [deactivate] tears the sync down (e.g. when the view stops being custom, or is closed)
 * by detaching the remote applier and clearing the viewer's composition.
 */
class CompositionSync(
    private val view: ComposedView,
    private val applier: CompositeNodeApplier,
) : NodeChangeTarget {

    private val sentNodes = mutableSetOf<Long>()
    private var active = false

    /**
     * Sends the current composition to the viewer and starts the lockstep sync of
     * further composition operations.
     *
     * Must be called when the composition is quiescent (between apply batches);
     * the initial tree walk reads the node tree directly.
     */
    fun activate() {
        if (active) {
            return
        }
        active = true

        // Initial composition: root content, then the full node tree.
        // A node's content is always sent before any edge that inserts it,
        // so the client's registry knows every id before it is referenced.
        sentNodes.add(view.root.id)
        val runtimeId = view.runtime.id
        ComposePayloadSender.send(view.viewer, CompositionInit(runtimeId, view.root))
        sendSubtree(view.root)

        // From here on, keep the viewer in lockstep with the composition
        applier.attachRemote(RemoteNodeApplier(view.root, runtimeId, view.viewer, view.runtime.linkIndex, sentNodes))
        view.addNodeChangeObserver(this)

        onPropertiesChanged(view.properties)
    }

    /**
     * Relays a change of the view's [properties] to the viewer.
     */
    fun onPropertiesChanged(properties: ViewProperties) {
        if (!active) {
            return
        }
        ComposePayloadSender.send(
            view.viewer,
            CompositionViewProperties(
                view.runtime.id,
                properties.dimensions.width.value,
                properties.dimensions.height.value,
                properties.title.component?.vanilla() ?: net.minecraft.network.chat.Component.empty(),
            )
        )
    }

    /**
     * Tears down the sync: detaches the remote applier, stops relaying content changes
     * and clears the viewer's composition.
     */
    fun deactivate() {
        if (!active) {
            return
        }
        active = false
        applier.detachRemote()
        view.removeNodeChangeObserver(this)
        sentNodes.clear()
        ComposePayloadSender.send(view.viewer, CompositionClear(view.runtime.id))
    }

    override fun onNodeContentChanged(node: LayoutNode) {
        if (!active) {
            return
        }
        if (!sentNodes.contains(node.id)) {
            // The node's content is still delivered together with its first insertion
            return
        }
        view.runtime.linkIndex.linkify(node)
        ComposePayloadSender.send(view.viewer, CompositionUpdateNode(view.runtime.id, node))
    }

    private fun sendSubtree(node: LayoutNode) {
        val runtimeId = view.runtime.id
        for ((index, child) in node.children.withIndex()) {
            sendNewNode(child)
            ComposePayloadSender.send(view.viewer, CompositionInsertNode(runtimeId, node.id, index, child.id))
            sendSubtree(child)
        }
    }

    private fun sendNewNode(node: LayoutNode) {
        if (sentNodes.add(node.id)) {
            view.runtime.linkIndex.linkify(node)
            ComposePayloadSender.send(view.viewer, CompositionNewNode(view.runtime.id, node))
        }
    }

}

/**
 * The plain text content of this [Component] and all of its children,
 * without any styling information.
 */
private fun Component.plainText(): String {
    val sb = StringBuilder()
    appendPlainText(sb)
    return sb.toString()
}

private fun Component.appendPlainText(sb: StringBuilder) {
    (this as? TextComponent)?.let { sb.append(it.content()) }
    for (child in children()) {
        child.appendPlainText(sb)
    }
}
