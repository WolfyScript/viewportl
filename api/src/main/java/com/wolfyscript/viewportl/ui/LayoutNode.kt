package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.ComposeNodeLifecycleCallback
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.MeasurePolicies
import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.ValueSync
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Measurable
import com.wolfyscript.viewportl.ui.layout.MeasureScope
import com.wolfyscript.viewportl.ui.layout.Measurements
import com.wolfyscript.viewportl.ui.layout.NodeArranger
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.TypedMeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.createMeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierData
import com.wolfyscript.viewportl.ui.modifier.SyncValueHolder
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.concurrent.atomic.AtomicLong

private val nodeIdGeneration = AtomicLong(0)
private fun generateNodeId(): Long = nodeIdGeneration.getAndIncrement()

internal fun Registry<MeasurePolicyType<*>>.registerEmptyMeasurePolicy() {
    register(MeasurePolicies.empty.key.key, createMeasurePolicyType(EmptyMeasurePolicyImpl.STREAM_CODEC))
}

class EmptyMeasurePolicyImpl : MeasurePolicy {

    companion object {

        internal val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, EmptyMeasurePolicyImpl> =
            StreamCodec.unit(EmptyMeasurePolicyImpl())

    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): Measurements = error("Failed to measure Layout: Layout is missing required MeasurePolicy!")

}

/**
 * Concrete implementation of [Node] representing a single element in the layout tree.
 *
 * A LayoutNode participates in measurement, arrangement, and modifier application within
 * the compose graph. Each instance is assigned a unique [id] at construction time and
 * maintains a parent-child hierarchy of [LayoutNode] instances.
 *
 * The node's layout behaviour is governed by its [measurePolicy], which defines how the
 * node measures itself and its children, and its [arranger], which handles placement of
 * children within the measured bounds. The [modifiers] attached to the node influence
 * both measurement and arrangement.
 *
 * LayoutNodes manage their lifecycle through attach and detach operations. When a node
 * is inserted into the graph via [insertChildAt], it and all its descendants are marked
 * as attached. When removed via [removeChildrenAt], [clearChildren], or [onChildRemoved],
 * the node and its subtree are detached.
 *
 * Implements [ComposeNodeLifecycleCallback] to handle reuse, deactivation, and release
 * events from the compose runtime.
 *
 * @param id A unique identifier for this node, generated automatically if not provided.
 */
class LayoutNode internal constructor(val view: View, val id: Long = generateNodeId()) : Node, ComposeNodeLifecycleCallback {

    override var parent: Node? = null
    internal val children = mutableListOf<LayoutNode>()
    var attached = false

    override val modifierStack = ModifierStackImpl()

    // TODO: Move to separate class
    private val valueSyncHandles = mutableListOf<ValueSync.Handle>()
    internal val remoteSyncModifiers = mutableListOf<ModifierData<*>>()
    ////

    override var modifiers: ModifierStackBuilder = Modifier
        set(value) {
            field = value

            remoteSyncModifiers.clear()
            for (modifier in value.data) {
                if (modifier.value is SyncValueHolder<*>) {
                    val remote = modifier.value.linkAndCreateRemote(this)
                    if (remote != null) {
                        remoteSyncModifiers.add(remote)
                        continue
                    }
                }
                remoteSyncModifiers.add(modifier.value)
            }

            modifierStack.update(this, value)
        }

    override var measurePolicy: TypedMeasurePolicy<*> = EmptyMeasurePolicy
        set(value) {
            // Node reused. MeasurePolicy was updated
            field = value

            // TODO: (Server Inventory / Client-side only) Invalidate measurements & request remeasure
        }

    // TODO: (Server Inventory / Client-side only)
    override val arranger: NodeArranger = NodeArrangerImpl(this)

    fun <T: Any> createLink(provider: ValueProvider<T>, streamCodec: StreamCodec<RegistryFriendlyByteBuf, T>): ValueSync.Handle {
        require(view is ComposedView) { "Cannot create value link for non-composed views!" }
        val handle = view.valueSync.register(provider, streamCodec)
        valueSyncHandles.add(handle)
        return handle
    }

    override fun insertChildAt(index: Int, child: Node) {
        if (child !is LayoutNode) {
            return
        }
        child.parent = this
        children.add(index, child)

        child.attach()
    }

    override fun removeChildrenAt(index: Int, count: Int) {
        for (i in index + count - 1 downTo index) {
            onChildRemoved(children[i])
            children.removeAt(i)
        }
    }

    override fun moveChildren(from: Int, to: Int, count: Int) {
        if (from == to) {
            return
        }

        var fromIndex: Int = from
        var toIndex: Int = (to - 1) + (count - 1)
        for (i in 0 until count) {
            if (from > to) {
                fromIndex = from + i
                toIndex = to + i
            }
            val child = children.removeAt(fromIndex)
            children.add(toIndex, child)
        }
    }

    fun onChildRemoved(child: LayoutNode) {
        child.parent = null

        child.detach()
    }

    override fun clearChildren() {
        for (child in children) {
            onChildRemoved(child)
        }

        children.clear()
    }

    override fun forEachChild(action: (Node) -> Unit) {
        children.forEach(action)
    }

    /**
     * Node was detached from the compose graph.
     */
    private fun detach() {
        attached = false

        valueSyncHandles.forEach { it.dispose() }
        valueSyncHandles.clear()
        remoteSyncModifiers.clear()
        modifierStack.onNodeDetach()
        children.forEach(LayoutNode::detach)
    }

    /**
     * Node was attached to the compose graph.
     */
    private fun attach() {
        modifierStack.onNodeAttach(this)
        attached = true
    }

    override fun onReuse() {
        assert(attached) { "onReuse called on non-attached Node" }



    }

    override fun onDeactivate() {
    }

    override fun onRelease() {
    }


    companion object {

        val EmptyMeasurePolicy = MeasurePolicies.empty.resolveOrThrow().createTypedMeasurePolicy(EmptyMeasurePolicyImpl())

        /**
         * Creates a new [LayoutNode] with the given [id], or a generated id if none is provided.
         *
         * Used to create nodes outside the api module (e.g. the client's root node).
         */
        fun create(view: View, id: Long = generateNodeId()): LayoutNode = LayoutNode(view, id)

    }

}