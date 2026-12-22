package com.wolfyscript.viewportl.runtime.slot

import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/**
 * The [Container] adapter of the [ViewportlUIMenu]: it maps the vanilla container reads and writes to
 * the view's [SlotInputModifierNode]s (`value`/`onValueChange`), so the vanilla click engine operates
 * on the composition's slot values.
 */
class ViewportlSlotInputContainer(var slotNodes: List<Pair<LayoutNode, SlotInputModifierNode>>) : Container {

    override fun getContainerSize(): Int = slotNodes.size

    override fun isEmpty(): Boolean = slotNodes.all { it.second.stack.value?.isEmpty ?: true }

    override fun getItem(index: Int): ItemStack = slotNodes[index].second.stack.value ?: ItemStack.EMPTY

    override fun removeItem(index: Int, amount: Int): ItemStack {
        val current = slotNodes[index].second.stack.value ?: ItemStack.EMPTY
        if (current.isEmpty()) {
            return ItemStack.EMPTY
        }
        val removed = current.split(amount)

        slotNodes[index].second.onValueChange(toSnapshot(current))
        return removed
    }

    override fun removeItemNoUpdate(index: Int): ItemStack {
        val node = slotNodes[index]
        val current = node.second.stack.value ?: ItemStack.EMPTY
        node.second.onValueChange(ItemStack.EMPTY.snapshot())
        return current
    }

    override fun setItem(index: Int, stack: ItemStack) {
        slotNodes[index].second.onValueChange(toSnapshot(stack))
    }

    override fun setChanged() {
        // viewportl syncs the values itself; no vanilla container change notification is needed
    }

    override fun stillValid(player: Player): Boolean = true

    override fun clearContent() {
        // The slot values are owned by the composition's state; the vanilla container must not wipe them.
    }

    private fun toSnapshot(stack: ItemStack) = if (stack.isEmpty()) ItemStack.EMPTY.snapshot() else stack.snapshot()

}