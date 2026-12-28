package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.layout.*
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Applies the [scroll][ScrollModifier] modifier with the given [data] to the stack.
 *
 * The scroll modifier relaxes the main-axis constraints of its node so its content can
 * exceed the viewport, shifts the children placement against the viewport by the synced
 * scroll offset and declares the viewport as a clip for the node's subtree. See
 * [ScrollModifier] for details.
 */
fun ModifierStackBuilder.scroll(data: ScrollModifier): ModifierStackBuilder {
    return push(ModifierTypes.scroll.resolveOrThrow().createTypedModifier(data))
}

/**
 * A synced scroll modifier that turns a layout node into a scroll area.
 *
 * Layout behaviour (the node's [LayoutModifierNode] part):
 * - the main-axis maximum constraint is relaxed to infinity, so the content is measured at
 *   its full (potentially overflowing) size
 * - the node reports the viewport size (the incoming constraints coerced) as its outer size
 * - the children placement is shifted by `-scrollOffset` (see
 *   [MeasureModification.placementOffset]), while the node itself (background, scrollbar)
 *   stays in place
 * - the viewport rectangle is declared as a clip for the node's subtree (see
 *   [MeasureModification.clip]).
 *
 */
interface ScrollModifier : ModifierData<ScrollModifierNode>, SyncedModifierData<ScrollModifierNode>,
    CustomPacketPayload {

    /**
     * The synced vertical scroll offset in layout units (0 = top)
     */
    val verticalOffset: SyncSlot<Float>

    /**
     * The synced horizontal scroll offset in layout units (0 = left)
     */
    val horizontalOffset: SyncSlot<Float>

    /**
     * Called when the vertical scroll offset changes
     */
    val onVerticalOffsetChange: (Float) -> Unit

    /**
     * Called when the horizontal scroll offset changes
     */
    val onHorizontalOffsetChange: (Float) -> Unit

    /**
     * How many layout units one scroll input step moves (see MC's `ScrollableLayout`, which uses 10)
     */
    val scrollRate: Int

    /**
     * Whether the vertical axis is scrollable
     */
    val vertical: Boolean

    /**
     * Whether the horizontal axis is scrollable
     */
    val horizontal: Boolean

    companion object {

        val ID: Identifier = Key.viewportl("modifier/scroll").toMc()
        val TYPE: CustomPacketPayload.Type<ScrollModifier> = CustomPacketPayload.Type(ID)

        /**
         * The value type of the scroll offsets. The primitive `float` codec decodes to a boxed
         * [java.lang.Float], so the class must be the boxed type for the client's type checks.
         */
        internal val OFFSET_TYPE = ValueType(ByteBufCodecs.FLOAT, Float::class.javaObjectType)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ScrollModifier> = StreamCodec.composite(
            SyncSlot.codec(OFFSET_TYPE), { it.verticalOffset },
            SyncSlot.codec(OFFSET_TYPE), { it.horizontalOffset },
            ByteBufCodecs.INT, { it.scrollRate },
            ByteBufCodecs.BOOL, { it.vertical },
            ByteBufCodecs.BOOL, { it.horizontal },
        ) { verticalOffset, horizontalOffset, scrollRate, vertical, horizontal ->
            ScrollModifierDataImpl(verticalOffset, horizontalOffset, {}, {}, scrollRate, vertical, horizontal)
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

/**
 * The [ModifierNode] part of the [ScrollModifier]: performs the constraint relaxation, the
 * children-placement offset and the clip declaration, and applies scroll input.
 *
 * Besides the layout contract, the node caches the content and viewport sizes of the last
 * layout pass (updated on every measure), which the scrollbar drawer and the clamping of
 * scroll input rely on.
 */
interface ScrollModifierNode : LayoutModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key
        get() = ClientDrawerKeys.scrollbar

    /** The view owning the node; used to re-resolve the value providers on updates. */
    val view: View

    /** The provider of the synced vertical scroll offset (layout units, 0 = top). */
    var verticalOffset: ValueProvider<Float>

    /** The provider of the synced horizontal scroll offset (layout units, 0 = left). */
    var horizontalOffset: ValueProvider<Float>

    var onVerticalOffsetChange: (Float) -> Unit

    var onHorizontalOffsetChange: (Float) -> Unit

    /** How many layout units one scroll input step moves. */
    var scrollRate: Int

    /** Whether the vertical axis is scrollable. */
    var vertical: Boolean

    /** Whether the horizontal axis is scrollable. */
    var horizontal: Boolean

    /** The content width of the last layout pass. */
    var contentWidth: Dp

    /** The content height of the last layout pass. */
    var contentHeight: Dp

    /** The viewport width of the last layout pass. */
    var viewportWidth: Dp

    /** The viewport height of the last layout pass. */
    var viewportHeight: Dp

    /**
     * Applies a scroll input of [amount] scroll steps (like the scroll wheel delta reported
     * by `mouseScrolled`).
     *
     * Server-side only: writes the clamped offset to the reactive state.
     * On the client this is a no-op. Scroll input is reported to the server instead
     * (see `InvokeScroll`).
     */
    fun scrollBy(amount: Float)

}

class ScrollModifierDataImpl(
    override val verticalOffset: SyncSlot<Float>,
    override val horizontalOffset: SyncSlot<Float>,
    override val onVerticalOffsetChange: (Float) -> Unit,
    override val onHorizontalOffsetChange: (Float) -> Unit,
    override val scrollRate: Int,
    override val vertical: Boolean,
    override val horizontal: Boolean,
) : ScrollModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(verticalOffset, horizontalOffset)

    override fun create(layoutNode: LayoutNode): ScrollModifierNode {
        return ScrollModifierNodeImpl(
            view = layoutNode.view,
            verticalOffset = verticalOffset.resolveProvider(layoutNode.view),
            horizontalOffset = horizontalOffset.resolveProvider(layoutNode.view),
            onVerticalOffsetChange = onVerticalOffsetChange,
            onHorizontalOffsetChange = onHorizontalOffsetChange,
            scrollRate = scrollRate,
            vertical = vertical,
            horizontal = horizontal,
        )
    }

    override fun update(node: ScrollModifierNode) {
        node.verticalOffset = verticalOffset.resolveProvider(node.view)
        node.horizontalOffset = horizontalOffset.resolveProvider(node.view)
        node.onVerticalOffsetChange = onVerticalOffsetChange
        node.onHorizontalOffsetChange = onHorizontalOffsetChange
        node.scrollRate = scrollRate
        node.vertical = vertical
        node.horizontal = horizontal
    }

}

class ScrollModifierNodeImpl(
    override val view: View,
    override var verticalOffset: ValueProvider<Float>,
    override var horizontalOffset: ValueProvider<Float>,
    override var onVerticalOffsetChange: (Float) -> Unit,
    override var onHorizontalOffsetChange: (Float) -> Unit,
    override var scrollRate: Int,
    override var vertical: Boolean,
    override var horizontal: Boolean,
) : ScrollModifierNode {

    override var contentWidth: Dp = Dp.Zero
    override var contentHeight: Dp = Dp.Zero
    override var viewportWidth: Dp = Dp.Zero
    override var viewportHeight: Dp = Dp.Zero

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        // Relax the scrollable axes so the content can exceed the viewport. The incoming
        // constraints are captured for the upward pass, which coerces the content size back
        // to the viewport (the node's outer size).
        var relaxed = constraints
        if (vertical) {
            relaxed = Constraints(relaxed.minWidth, relaxed.maxWidth, relaxed.minHeight, Dp.Infinity)
        }
        if (horizontal) {
            relaxed = Constraints(relaxed.minWidth, Dp.Infinity, relaxed.minHeight, relaxed.maxHeight)
        }

        return modifyLayout(relaxed) { childMeasure ->
            val contentWidth = childMeasure.measuredWidth
            val contentHeight = childMeasure.measuredHeight
            this@ScrollModifierNodeImpl.contentWidth = contentWidth
            this@ScrollModifierNodeImpl.contentHeight = contentHeight

            val width = constraints.constrainWidth(contentWidth)
            val height = constraints.constrainHeight(contentHeight)
            this@ScrollModifierNodeImpl.viewportWidth = width
            this@ScrollModifierNodeImpl.viewportHeight = height

            val verticalOffset = (this@ScrollModifierNodeImpl.verticalOffset.value ?: 0f)
                .coerceIn(0f, maxOf(0f, contentHeight.value - height.value))
            val horizontalOffset = (this@ScrollModifierNodeImpl.horizontalOffset.value ?: 0f)
                .coerceIn(0f, maxOf(0f, contentWidth.value - width.value))

            modifyMeasure(
                measuredWidth = width,
                measuredHeight = height,
                offset = Offset.Zero,
                placementOffset = Offset(
                    if (horizontal) (-horizontalOffset).dp else Dp.Zero,
                    if (vertical) (-verticalOffset).dp else Dp.Zero,
                ),
                clip = DrawBounds(Offset.Zero, width, height),
            )
        }
    }

    override fun scrollBy(amount: Float) {
        val rate = scrollRate.toFloat()
        if (vertical) {
            val state = verticalOffset.value ?: return
            val max = maxOf(0f, contentHeight.value - viewportHeight.value)
            onVerticalOffsetChange((state - amount * rate).coerceIn(0f, max))
        } else if (horizontal) {
            val state = horizontalOffset.value ?: return
            val max = maxOf(0f, contentWidth.value - viewportWidth.value)
            onHorizontalOffsetChange((state - amount * rate).coerceIn(0f, max))
        }
    }

}

internal fun Registry<ModifierType<*, *>>.registerScrollModifier() {
    register(
        ModifierTypes.scroll.key.key,
        createModifierType(ScrollModifier::class.java, ScrollModifierNode::class.java, ScrollModifier.STREAM_CODEC)
    )
}