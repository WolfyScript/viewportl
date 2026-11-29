package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.ComposeNodeLifecycleCallback
import com.mojang.serialization.Codec
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.MeasurePolicies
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
import com.wolfyscript.viewportl.ui.modifier.TypedModifier
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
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
class LayoutNode internal constructor(val id: Long = generateNodeId()) : Node, ComposeNodeLifecycleCallback {

    override var parent: Node? = null
    internal val children = mutableListOf<LayoutNode>()

    override val modifierStack = ModifierStackImpl()
    override var modifiers: ModifierStackBuilder = Modifier
        set(value) {
            field = value
            modifierStack.update(value)
        }

    override val arranger: NodeArranger = NodeArrangerImpl(this)
    override var measurePolicy: TypedMeasurePolicy<*> = EmptyMeasurePolicy
        set(value) {
            // Node reused. MeasurePolicy was updated
            field = value

            // TODO: Invalidate measurements & request remeasure
        }

    var attached = false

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

        modifierStack.onNodeDetach()
        children.forEach(LayoutNode::detach)
    }

    /**
     * Node was attached to the compose graph.
     */
    private fun attach() {
        modifierStack.onNodeAttach()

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
        fun create(id: Long = generateNodeId()): LayoutNode = LayoutNode(id)

        /**
         * Wire codec for the entire [LayoutNode] subtree: the node [id], its children
         * (recursively), its [modifiers][ModifierStackBuilder] data and its [measurePolicy].
         *
         * The stateful modifier stack is not encoded, it is rebuilt from the encoded
         * [ModifierData][com.wolfyscript.viewportl.ui.modifier.ModifierData]s on decode.
         * The [arranger] is not encoded either, as it is derived from the node itself.
         * Decoded subtrees are detached; inserting them into the live graph via
         * [insertChildAt] attaches them.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, LayoutNode> = StreamCodec.recursive { self ->
            StreamCodec.of(
                { output, node ->
                    output.writeVarLong(node.id)

                    output.writeVarInt(node.children.size)
                    for (child in node.children) {
                        self.encode(output, child)
                    }

                    val modifierData = node.modifiers.data
                    output.writeVarInt(modifierData.size)
                    for (modifier in modifierData) {
                        if (modifier.type.streamCodec != null) {
                            TypedModifier.STREAM_CODEC.encode(output, modifier)
                        }
                    }

                    TypedMeasurePolicy.STREAM_CODEC.encode(output, node.measurePolicy)
                },
                { input ->
                    val node = LayoutNode(input.readVarLong())

                    val childCount = input.readVarInt()
                    for (i in 0 until childCount) {
                        val child = self.decode(input)
                        // Linked directly instead of via insertChildAt so that decoding
                        // does not attach the subtree.
                        child.parent = node
                        node.children.add(child)
                    }

                    val modifierCount = input.readVarInt()
                    val builder = SimpleModifierStackBuilder()
                    for (i in 0 until modifierCount) {
                        builder.push(TypedModifier.STREAM_CODEC.decode(input))
                    }
                    node.modifiers = builder

                    node.measurePolicy = TypedMeasurePolicy.STREAM_CODEC.decode(input)

                    node
                }
            )
        }

        /**
         * Wire codec for the flat content of a single [LayoutNode]: its [id], its
         * [modifiers][ModifierStackBuilder] data and its [measurePolicy].
         *
         * Unlike [STREAM_CODEC], the children are not encoded: structural
         * (parent/child) information is carried by the insert/remove/move payloads,
         * which reference node ids only. Decoded nodes are detached.
         *
         * Only modifiers whose data is a [CustomPacketPayload] are encoded.
         */
        val FLAT_STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, LayoutNode> = StreamCodec.of(
            { output, node ->
                output.writeVarLong(node.id)

                val encodableModifiers = node.modifiers.data.filter { it.type.streamCodec != null }
                output.writeVarInt(encodableModifiers.size)
                for (modifier in encodableModifiers) {
                    TypedModifier.STREAM_CODEC.encode(output, modifier)
                }

                TypedMeasurePolicy.STREAM_CODEC.encode(output, node.measurePolicy)
            },
            { input ->
                val node = LayoutNode(input.readVarLong())

                val modifierCount = input.readVarInt()
                val builder = SimpleModifierStackBuilder()
                for (i in 0 until modifierCount) {
                    builder.push(TypedModifier.STREAM_CODEC.decode(input))
                }
                node.modifiers = builder

                node.measurePolicy = TypedMeasurePolicy.STREAM_CODEC.decode(input)

                node
            }
        )

    }

}