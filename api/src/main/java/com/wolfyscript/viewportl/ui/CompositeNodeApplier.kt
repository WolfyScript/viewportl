package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.AbstractApplier

/**
 * An [AbstractApplier] that dispatches every node operation to a fixed number of appliers,
 * keeping them in lockstep.
 *
 * Used to build the local model tree ([ModelNodeApplier]) while optionally syncing the
 * same operations to a remote viewer ([RemoteNodeApplier]) in a single pass.
 *
 * The [remote] applier can be attached later (e.g. once it is known that the composition
 * is to be synced, which is only determined by the view's properties during the first
 * composition); until then only the [model] applier is used. A previously attached remote
 * applier can be [removed][detachRemote], e.g. when a synced view stops being synced.
 *
 * Both appliers operate on the same [root][root] node and receive the same operation
 * sequence, so their internal `current` tracking stays in lockstep.
 *
 * @param onEndChanges invoked after every completed apply batch (after all node
 *        operations of the batch have been forwarded), before the remember observer
 *        dispatch. A safe point to react to tree changes (e.g. activate the sync).
 */
class CompositeNodeApplier(
    root: Node,
    private val model: ModelNodeApplier,
    private var remote: RemoteNodeApplier? = null,
    private val onEndChanges: () -> Unit = {},
) : AbstractApplier<Node>(root) {

    /**
     * Attaches a [RemoteNodeApplier] that receives all further operations in lockstep
     * with the [model] applier.
     *
     * @throws IllegalStateException when a remote applier is already attached
     */
    fun attachRemote(applier: RemoteNodeApplier) {
        if (remote != null) {
            throw IllegalStateException("A remote applier is already attached")
        }
        remote = applier
    }

    /**
     * Removes the attached [RemoteNodeApplier], stopping the sync of further operations.
     */
    fun detachRemote() {
        remote = null
    }

    override fun onBeginChanges() {
        model.onBeginChanges()
        remote?.onBeginChanges()
    }

    override fun onEndChanges() {
        model.onEndChanges()
        remote?.onEndChanges()
        onEndChanges()
    }

    override fun insertTopDown(index: Int, instance: Node) {
        model.insertTopDown(index, instance)
        remote?.insertTopDown(index, instance)
    }

    override fun insertBottomUp(index: Int, instance: Node) {
        model.insertBottomUp(index, instance)
        remote?.insertBottomUp(index, instance)
    }

    override fun remove(index: Int, count: Int) {
        model.remove(index, count)
        remote?.remove(index, count)
    }

    override fun move(from: Int, to: Int, count: Int) {
        model.move(from, to, count)
        remote?.move(from, to, count)
    }

    override fun onClear() {
        model.clear()
        remote?.clear()
    }

}
