package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.AbstractApplier
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.runtime.CompositionSync

/**
 * An [androidx.compose.runtime.Applier] that dispatches every node operation to a local model and optional network sync.
 *
 * Used to build the local model tree ([ModelNodeApplier]) while optionally syncing the
 * same operations to a remote viewer ([CompositionSync]) in a single pass.
 *
 * That way they both operate on the same [root][root] node and receive the same operation
 * sequence, so their state is synchronized.
 */
class CompositeNodeApplier(
    root: Node,
    val model: ModelNodeApplier,
    val sync: CompositionSync? = null
) : AbstractApplier<Node>(root) {

    private val treeLock = Any()

    /**
     * Runs [block] with exclusive access to the [model] tree.
     */
    fun <T> withTreeLock(block: () -> T): T {
        return synchronized(treeLock, block)
    }

    override fun up() {
        super.up()
        model.up()
    }

    override fun down(node: Node) {
        super.down(node)
        model.down(node)
    }

    override fun reuse() {
        super.reuse()
        model.reuse()
    }

    override fun onBeginChanges() {
        ScafallProvider.get().logger.info("Begin Composition!")
        sync?.onCompositionBegin()
    }

    override fun onEndChanges() {
        model.onEndChanges()
        sync?.onCompositionComplete()
        ScafallProvider.get().logger.info("Completed Composition!")
    }

    override fun insertTopDown(index: Int, instance: Node) {
        // No-op, the applier adds subtrees bottom up
    }

    override fun insertBottomUp(index: Int, instance: Node) {
        model.insertBottomUp(index, instance)
        sync?.insertBottomUp(current as LayoutNode, index, instance)
    }

    override fun remove(index: Int, count: Int) {
        model.remove(index, count)
        sync?.remove(current as LayoutNode, index, count)
    }

    override fun move(from: Int, to: Int, count: Int) {
        model.move(from, to, count)
        sync?.move(current as LayoutNode, from, to, count)
    }

    override fun onClear() {
        model.onClear()
    }

}
