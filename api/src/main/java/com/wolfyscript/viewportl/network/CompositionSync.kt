package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.NodeChangeTarget
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.Node

/**
 * Syncs the composition of a [com.wolfyscript.viewportl.runtime.ComposedView] to its (remote) viewer.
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
 * [activate] initiates the composition on the client by sending over the runtime id
 * and the root [Node].
 *
 * The [sentNodes] is used to decide whether a node content change notification
 * results in an update payload (sent nodes) or nothing (nodes whose content is
 * still delivered with their first insertion).
 *
 * Node content changes of already sent nodes are relayed as
 * [CompositionUpdateNode][CompositionUpdateNode]
 * via the [com.wolfyscript.viewportl.runtime.NodeChangeTarget] implementation.
 *
 * [deactivate] tears the sync down by clearing the viewer's composition.
 *
 * ### Batching
 * The composition is buffered in a batch and sent once the composition is complete.
 *
 * This gives up a slower initial response (when sending each instruction separate)
 * for a faster composition on the client, as the client only needs to iterate over the batch of instructions.
 * Additionally, it mitigates possible delays between instructions that could result in an incomplete composition on the client.
 * Instead, if there are network issues then the entire composition is lost, and the batched instructions could be resent.
 *
 */
class CompositionSync(
    private val view: ComposedView
) : NodeChangeTarget {

    private val sentNodes = mutableSetOf<Long>()
    private var active = false

    private val syncBatch = mutableListOf<CompositionInstruction>()

    /**
     * Initiates the composition by sending over the root node and view properties to set up the view on the client.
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
            syncBatch.add(CompositionNewNode(node.toLayoutProperty()))
        }
    }

    fun insertBottomUp(current: LayoutNode, index: Int, instance: Node) {
        val childNode = instance as LayoutNode
        ensureNodeSynced(current)
        ensureNodeSynced(childNode)
        syncBatch.add(CompositionInsertNode(current.id, index, childNode.id))
    }

    fun remove(current: LayoutNode, index: Int, count: Int) {
        syncBatch.add(CompositionRemoveNodes(current.id, index, count))
    }

    fun move(current: LayoutNode, from: Int, to: Int, count: Int) {
        syncBatch.add(CompositionMoveNodes(current.id, from, to, count))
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
        syncBatch.clear()
        view.valueSync.onCompositionBegin()
    }

    fun onCompositionComplete() {
        ComposePayloadSender.send(view.viewer, CompositionComplete(view.runtime.id, syncBatch))
        view.valueSync.onCompositionComplete()
    }

    /**
     * Sends the content of every node below the [root][ComposedView.root] to the
     * viewer, top-down: a [CompositionNewNode] for each node before the
     * [CompositionInsertNode] edges of its subtree.
     *
     * The root itself is not sent: it was already delivered with the
     * [CompositionInit][CompositionInit] payload.
     */
    private fun replayTree() {
        val root = view.root
        val children = root.children.toList()
        for (index in children.indices) {
            val child = children[index]
            replayNode(child)
            syncBatch.add(CompositionInsertNode(root.id, index, child.id))
        }
    }

    private fun replayNode(node: LayoutNode) {
        if (sentNodes.add(node.id)) {
            syncBatch.add(CompositionNewNode(node.toLayoutProperty()))
        }
        val children = node.children.toList()
        for (index in children.indices) {
            val child = children[index]
            replayNode(child)
            syncBatch.add(CompositionInsertNode(node.id, index, child.id))
        }
    }

}
