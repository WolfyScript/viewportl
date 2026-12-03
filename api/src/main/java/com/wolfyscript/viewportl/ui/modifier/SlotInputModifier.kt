package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.LayoutNode

/**
 * Adds a slot input modifier to the modifier stack that defines how an item slot behaves,
 * including placement and removal constraints and value change notification.
 *
 * @param canPlace A predicate that determines whether the given item stack is allowed to be placed into the slot.
 * @param canTake A predicate that determines whether the given item stack is allowed to be taken from the slot.
 * @param onValueChange A callback invoked whenever the value of the slot changes, receiving the new item stack.
 * @param value A supplier that returns the current item stack displayed in the slot.
 * @return This [ModifierStackBuilder] with the [SlotInputModifierImpl] pushed onto the stack.
 */
fun ModifierStackBuilder.slotInput(
    canPlace: (stack: ItemStackSnapshot) -> Boolean = { _ -> true },
    canTake: (stack: ItemStackSnapshot) -> Boolean = { _ -> true },
    onValueChange: (stack: ItemStackSnapshot) -> Unit = { _ -> },
    value: () -> ItemStackSnapshot
) = push(
    ModifierTypes.slot,
    SlotInputModifierImpl(
        canPlace,
        canTake,
        onValueChange,
        value
    )
)

internal fun Registry<ModifierType<*, *>>.registerSlotInputModifier() {
    register(
        ModifierTypes.slot.key.key,
        createModifierType(
            SlotInputModifierImpl::class.java,
            SlotInputModifierNode::class.java,
        )
    )
}

interface SlotInputEventScope {}

interface SlotInputModifier<T: SlotInputModifierNode> : ModifierData<T> {

    val canPlace: (stack: ItemStackSnapshot) -> Boolean
    val canTake: (stack: ItemStackSnapshot) -> Boolean
    val onValueChange: (stack: ItemStackSnapshot) -> Unit
    val value: () -> ItemStackSnapshot

}

interface SlotInputModifierNode : ModifierNode, InventoryDrawModifierNode {

    val canPlace: (stack: ItemStackSnapshot) -> Boolean
    val canTake: (stack: ItemStackSnapshot) -> Boolean
    val onValueChange: (stack: ItemStackSnapshot) -> Unit
    val value: () -> ItemStackSnapshot

    fun SlotInputEventScope.onPlaceStack(x: Int, y: Int, cursor: ItemStackSnapshot, currentStack: ItemStackSnapshot)

    fun SlotInputEventScope.onTakeStack(x: Int, y: Int, cursor: ItemStackSnapshot, currentStack: ItemStackSnapshot)

}

class SlotInputModifierImpl(
    override val canPlace: (stack: ItemStackSnapshot) -> Boolean,
    override val canTake: (stack: ItemStackSnapshot) -> Boolean,
    override val onValueChange: (stack: ItemStackSnapshot) -> Unit,
    override val value: () -> ItemStackSnapshot
) : SlotInputModifier<SlotInputModifierNode> {

    override fun create(layoutNode: LayoutNode): SlotInputModifierNode {
        return SlotInputModifierNodeImpl(canPlace, canTake, onValueChange, value)
    }

    override fun update(node: SlotInputModifierNode) {
        node as SlotInputModifierNodeImpl
        node.canPlace = canPlace
        node.canTake = canTake
        node.onValueChange = onValueChange
    }

}

class SlotInputModifierNodeImpl(
    override var canPlace: (stack: ItemStackSnapshot) -> Boolean,
    override var canTake: (stack: ItemStackSnapshot) -> Boolean,
    override var onValueChange: (stack: ItemStackSnapshot) -> Unit,
    override val value: () -> ItemStackSnapshot
) : SlotInputModifierNode {

    private var previousScope: InventoryDrawScope? = null

    override fun SlotInputEventScope.onPlaceStack(
        x: Int,
        y: Int,
        cursor: ItemStackSnapshot,
        currentStack: ItemStackSnapshot,
    ) {
        TODO("Not yet implemented")
    }

    override fun SlotInputEventScope.onTakeStack(
        x: Int,
        y: Int,
        cursor: ItemStackSnapshot,
        currentStack: ItemStackSnapshot,
    ) {
        TODO("Not yet implemented")
    }

    override fun onAttach(layoutNode: LayoutNode) {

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

    override fun onDetach() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun InventoryDrawScope.draw() {
        // TODO: invalidate rendering
        this.drawStack(stack = value())
        previousScope = this
    }
}