package com.wolfyscript.viewportl.runtime.slot

import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

/**
 * A vanilla [net.minecraft.world.inventory.Slot] backed by a [com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode]:
 * `mayPlace`/`mayPickup` delegate to the modifier's `canPlace`/`canTake` predicates.
 */
class ViewportlInputSlot(
    container: ViewportlSlotInputContainer,
    slotIndex: Int,
    val node: LayoutNode,
    val slotNode: SlotInputModifierNode,
) : Slot(
    container,
    slotIndex,
    // Why does the server-side (shared) slot have coordinates?? ignore the position and set it in the widget instead.
    0, 0,
    Section.CONTAINER
) {

    override fun mayPlace(stack: ItemStack): Boolean = slotNode.canPlace(stack.snapshot())

    override fun mayPickup(player: Player): Boolean = slotNode.canTake(item.snapshot())

}