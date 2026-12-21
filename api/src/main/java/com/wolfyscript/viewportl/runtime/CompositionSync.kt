package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CompositionClear
import com.wolfyscript.viewportl.network.CompositionComplete
import com.wolfyscript.viewportl.network.CompositionInit
import com.wolfyscript.viewportl.network.CompositionInsertNode
import com.wolfyscript.viewportl.network.CompositionMoveNodes
import com.wolfyscript.viewportl.network.CompositionNewNode
import com.wolfyscript.viewportl.network.CompositionRemoveNodes
import com.wolfyscript.viewportl.network.CompositionUpdateNode
import com.wolfyscript.viewportl.network.toLayoutProperty
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.Node

/**
 * Syncs the composition of a [ComposedView] to its (remote) viewer.
 *
 * The protocol is split into two parts:
 * - **Node content** (id, modifiers, measure policy) is sent exactly once per
 *   node via [CompositionNewNode], at the point the node is inserted.
 *   *Note: only registered [ModifierTypes][com.wolfyscript.viewportl.ui.modifier.ModifierTypes] and [MeasurePolicies][com.wolfyscript.viewportl.foundation.MeasurePolicies] are encoded and decoded on the client.
 *   The client must know the registered type as well to decode them!*
 * - **Structure** (parent/child relations) is sent via id-only payloads
 *   ([CompositionInsertNode], [CompositionRemoveNodes], [CompositionMoveNodes]) and
 *   [CompositionClear].
 *
 * Interaction links are resolved by the server walking its model tree, so the
 * client only ever needs the node id and the index of the clicked clickable
 * modifier.
 *
 * [activate] initiates the composition on the client by sending over the runtime id
 * and the root [Node].
 *
 * The [sentNodes] is used to decide whether a node content change notification
 * results in an update payload (sent nodes) or nothing (nodes whose content is
 * still delivered with their first insertion).
 *
 * The syncs are not buffered: every operation is sent immediately, so the
 * client's tree always mirrors the server's tree as of the last operation.
 * On desync it is possible to recover by replaying the entire model tree.
 *
 * Node content changes of already sent nodes are relayed as
 * [CompositionUpdateNode][com.wolfyscript.viewportl.network.CompositionUpdateNode]
 * via the [NodeChangeTarget] implementation.
 *
 * Value sync is ack-triggered: a batch ends with [CompositionComplete], the client acks it
 * with [ValueSyncReady][com.wolfyscript.viewportl.network.ValueSyncReady] once all its value
 * codecs are registered, and the server then sends the pending
 * [ValueUpdate][com.wolfyscript.viewportl.network.ValueUpdate]s. This keeps
 * the codec-before-value ordering causal (the client decodes values on its network thread,
 * while codecs are registered by handlers on the game thread).
 *
 * [deactivate] tears the sync down by clearing the viewer's composition.
 */
class CompositionSync(
    private val view: ComposedView
) : NodeChangeTarget {

    private val sentNodes = mutableSetOf<Long>()
    private var active = false

    /**
     * Replays the current model tree to the viewer and attaches the remote applier.
     *
     * Must be called at a quiescent point on the recomposer thread (no apply batch
     * in flight); see [ComposedView.tryActivateSync].
     */
    fun activate() {
        require(!active) { "Sync is already active" }
        active = true
        view.addNodeChangeObserver(this)
        ComposePayloadSender.send(view.viewer, CompositionInit(view.runtime.id, view.root.toLayoutProperty()))
        view.sendViewProperties()
        // The root's content was already delivered with the
        // CompositionInit[com.wolfyscript.viewportl.network.CompositionInit] payload,
        // so it counts as sent: its further content changes are relayed as
        // CompositionUpdateNode, and it is never re-sent as a new node.
        sentNodes.add(view.root.id)
    }

    /**
     * Tears down the sync: Stops relaying content changes and clears the viewer's composition.
     */
    fun deactivate() {
        if (!active) {
            return
        }
        active = false
        view.removeNodeChangeObserver(this)
        sentNodes.clear()
        ComposePayloadSender.send(view.viewer, CompositionClear(view.runtime.id))
    }

    private fun ensureNodeSynced(node: LayoutNode) {
        if (sentNodes.add(node.id)) {
            ComposePayloadSender.send(view.viewer, CompositionNewNode(view.runtime.id, node.toLayoutProperty()))
        }
    }

    fun insertBottomUp(current: LayoutNode, index: Int, instance: Node) {
        val childNode = instance as LayoutNode
        ensureNodeSynced(current)
        ensureNodeSynced(childNode)
        ComposePayloadSender.send(view.viewer, CompositionInsertNode(view.runtime.id, current.id, index, childNode.id))
    }

    fun remove(current: LayoutNode, index: Int, count: Int) {
        ComposePayloadSender.send(view.viewer, CompositionRemoveNodes(view.runtime.id, current.id, index, count))
    }

    fun move(current: LayoutNode, from: Int, to: Int, count: Int) {
        ComposePayloadSender.send(view.viewer, CompositionMoveNodes(view.runtime.id, current.id, from, to, count))
    }

    override fun onNodeContentChanged(node: LayoutNode) {
        if (!active) {
            return
        }
        if (!sentNodes.contains(node.id)) {
            // The node's content is still delivered together with its first insertion
            return
        }
        ComposePayloadSender.send(view.viewer, CompositionUpdateNode(view.runtime.id, node.toLayoutProperty()))
    }

    fun onCompositionBegin() {
        view.valueSync.onCompositionBegin()
    }

    fun onCompositionComplete() {
        ComposePayloadSender.send(view.viewer, CompositionComplete(view.runtime.id))
    }

    /**
     * Sends the content of every node below the [root][ComposedView.root] to the
     * viewer, top-down: a [CompositionNewNode] for each node before the
     * [CompositionInsertNode] edges of its subtree.
     *
     * The root itself is not sent: it was already delivered with the
     * [CompositionInit][com.wolfyscript.viewportl.network.CompositionInit] payload.
     */
    private fun replayTree() {
        val root = view.root
        val children = root.children.toList()
        for (index in children.indices) {
            val child = children[index]
            replayNode(child)
            ComposePayloadSender.send(view.viewer, CompositionInsertNode(view.runtime.id, root.id, index, child.id))
        }
    }

    private fun replayNode(node: LayoutNode) {
        if (sentNodes.add(node.id)) {
            ComposePayloadSender.send(view.viewer, CompositionNewNode(view.runtime.id, node.toLayoutProperty()))
        }
        val children = node.children.toList()
        for (index in children.indices) {
            val child = children[index]
            replayNode(child)
            ComposePayloadSender.send(view.viewer, CompositionInsertNode(view.runtime.id, node.id, index, child.id))
        }
    }


}
