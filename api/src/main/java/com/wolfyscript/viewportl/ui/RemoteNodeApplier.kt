package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.AbstractApplier
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CompositionClear
import com.wolfyscript.viewportl.network.CompositionInsertNode
import com.wolfyscript.viewportl.network.CompositionMoveNodes
import com.wolfyscript.viewportl.network.CompositionNewNode
import com.wolfyscript.viewportl.network.CompositionRemoveNodes
import com.wolfyscript.viewportl.network.LinkIndex
import com.wolfyscript.viewportl.viewportl
import java.util.UUID

/**
 * An [AbstractApplier] that syncs the layout node tree to a single
 * remote viewer instead of building a local model.
 *
 * The protocol is split into two parts:
 * - **Node content** (id, modifiers, measure policy) is sent exactly once per
 *   node via [CompositionNewNode], at the point the node is inserted.
 * - **Structure** (parent/child relations) is sent via id-only payloads
 *   ([CompositionInsertNode], [CompositionRemoveNodes], [CompositionMoveNodes]) and
 *   [CompositionClear].
 *
 * Before a node's content is sent, it is passed through [LinkIndex.linkify],
 * so that [clickable][com.wolfyscript.viewportl.ui.modifier.ClickableModifier]
 * modifiers are registered as interaction links and their ids cross the wire.
 *
 * The [sentNodes] set is shared with the owning sync, which uses it to decide
 * whether a node content change notification results in an update payload
 * (sent nodes) or nothing (nodes whose content is still delivered with their
 * first insertion).
 *
 * The applier does not buffer: every operation is sent immediately, so the
 * client's tree always mirrors the server's tree as of the last operation.
 */
class RemoteNodeApplier(
    root: Node,
    private val runtimeId: Long,
    private val viewer: UUID,
    private val linkIndex: LinkIndex,
    private val sentNodes: MutableSet<Long> = mutableSetOf(),
) : AbstractApplier<Node>(root) {

    override fun insertTopDown(index: Int, instance: Node) {
        // No-op. The node's content (measure policy, modifiers) is only fully
        // set once its UpdateNode operations have run, which happens before
        // insertBottomUp. Sending from here would miss the content.
    }

    private fun ensureNodeSynced(node: LayoutNode) {
        if (sentNodes.add(node.id)) {
            linkIndex.linkify(node)
            ComposePayloadSender.send(viewer, CompositionNewNode(runtimeId, node))
        }
    }

    override fun insertBottomUp(index: Int, instance: Node) {
        val childNode = instance as LayoutNode
        val parent = current as LayoutNode
        ensureNodeSynced(parent)
        ensureNodeSynced(childNode)
        ComposePayloadSender.send(viewer, CompositionInsertNode(runtimeId, parent.id, index, childNode.id))
    }

    override fun remove(index: Int, count: Int) {
        ComposePayloadSender.send(viewer, CompositionRemoveNodes(runtimeId, (current as LayoutNode).id, index, count))
    }

    override fun move(from: Int, to: Int, count: Int) {
        ComposePayloadSender.send(viewer, CompositionMoveNodes(runtimeId, (current as LayoutNode).id, from, to, count))
    }

    override fun onClear() {
        sentNodes.clear()
        ComposePayloadSender.send(viewer, CompositionClear(runtimeId))
    }

    override fun onBeginChanges() {

    }

    override fun onEndChanges() {
        ScafallProvider.get().logger.info("Completed Composition!")
    }

}
