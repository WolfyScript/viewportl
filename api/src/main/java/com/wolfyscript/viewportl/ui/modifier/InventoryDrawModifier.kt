package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.layout.Offset

/**
 * Adds an inventory draw modifier to this [ModifierStack] that renders content into inventory slots.
 *
 * The provided draw function will be invoked within an [InventoryDrawScope], allowing
 * rendering of item stacks into slots relative to the current section's origin.
 *
 * @param fn the draw function executed within an [InventoryDrawScope] to render content into inventory slots
 */
fun ModifierStackBuilder.drawToSlots(fn: InventoryDrawScope.() -> Unit) =
    push(ModifierTypes.inventoryDraw, InventoryDrawModifierDataImpl(fn))


internal fun Registry<ModifierType<*, *>>.registerInventoryDrawModifier() {
    register(
        ModifierTypes.inventoryDraw.key.key,
        createModifierType(
            InventoryDrawModifierDataImpl::class.java,
            InventoryDrawModifierNode::class.java,
            null
        )
    )
}

interface InventoryDrawModifierData<T: InventoryDrawModifierNode> : ModifierData<T> {

    val draw: InventoryDrawScope.() -> Unit

}

/**
 * A nested scope that allows drawing into a section of an Inventory.
 *
 * Positioning is taken care by the scope, so draw calls are always relative to the origin of the current section.
 */
interface InventoryDrawScope {

    val nodeOffset: Offset

    /**
     * The width in slots of the current section
     */
    val width: Int

    /**
     * The height in slots of the current section
     */
    val height: Int

    /**
     * Draws the specified [stack] into a slot of size 1x1.
     *
     * [offset] offset relative to this sections origin 0,0
     *
     * [stack] the stack to render into the slot
     */
    fun drawStack(offset: Offset = Offset.Zero, stack: ItemStackSnapshot)

    fun clear()

}

interface InventoryDrawModifierNode : ModifierNode {

    fun InventoryDrawScope.draw()

}

class InventoryDrawModifierDataImpl(
    override val draw: InventoryDrawScope.() -> Unit
) : InventoryDrawModifierData<InventoryDrawModifierNode> {

    override fun create(layoutNode: LayoutNode): InventoryDrawModifierNodeImpl {
        return InventoryDrawModifierNodeImpl(draw)
    }

    override fun update(node: InventoryDrawModifierNode) {
        node as InventoryDrawModifierNodeImpl
        node.onDraw = draw
    }

}

class InventoryDrawModifierNodeImpl(
    internal var onDraw: InventoryDrawScope.() -> Unit
) : LifecycleAwareModifierNode(), InventoryDrawModifierNode {

    private var previousScope: InventoryDrawScope? = null

    override fun InventoryDrawScope.draw() {
        onDraw()
        previousScope = this
    }

    override fun onMeasurementsChanged() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun onLayoutChanged() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun onAttach() {

    }

    override fun onDetach() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

}