package com.wolfyscript.viewportl.runtime.slot

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode
import net.minecraft.network.HashedStack
import net.minecraft.network.chat.Component
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.flag.FeatureFlagSet
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.ItemStack

/**
 * Vanilla container bridge for the view's slot input modifiers.
 *
 * It adapts the [SlotInputModifierNode]s of the composition to a vanilla [AbstractContainerMenu],
 * so clicks are resolved by the vanilla click engine ([clicked] / `doClick`)
 * instead of hand-rolled semantics: [ViewportlInputSlot] delegates `mayPlace`/`mayPickup` to the
 * modifier's `canPlace`/`canTake`, and [ViewportlSlotInputContainer] maps the vanilla container reads and
 * writes to the modifier's `value`/`onValueChange`.
 *
 * The vanilla container broadcast is suppressed (viewportl syncs the slot values
 * itself), and the slot list is rebuilt from the current tree on layout change.
 */
class ViewportlUIMenu(containerId: Int, val inventory: Inventory) :
    AbstractContainerMenu(SLOT_MENU_TYPE, containerId) {

    companion object {

        val PROVIDER: MenuProvider = object : MenuProvider {

            override fun getDisplayName(): Component = Component.empty()

            override fun createMenu(containerId: Int, inventory: Inventory, player: Player): AbstractContainerMenu? {
                val view = Viewportl.get().server?.guiManager?.getViewRuntime(player.uuid)?.views[player.uuid];
                if (view != null) {
                    return ViewportlUIMenu(containerId, inventory)
                }
                return null
            }
        }

        val SLOT_MENU_TYPE: MenuType<ViewportlUIMenu> = MenuType(
            { windowId, inventory ->
                ViewportlUIMenu(windowId, inventory)
            },
            FeatureFlagSet.of(),
        )

    }

    init {
        addStandardInventorySlots(inventory, /* offsets are ignored by viewportl during layout/draw */ 0, 0)
    }

    /**
     * The container adapter backing the menu's slots with the view's slot input modifiers.
     * On the server side these values are accessed directly, while on the client they are accessed via cached values.
     * @see com.wolfyscript.viewportl.ui.ValueProvider
     * @see com.wolfyscript.viewportl.runtime.ValueProviderSyncIndex
     */
    val container = ViewportlSlotInputContainer(emptyList())

    /**
     * Replaces the backing slot list and rebuilds the menu's slots to match it, so the menu's slot
     * indices address the current tree's slot input modifiers (in list order).
     */
    fun setSlotNodes(slotNodes: List<Pair<LayoutNode, SlotInputModifierNode>>) {
        container.slotNodes = slotNodes
        slots.clear()
        for (index in slotNodes.indices) {
            val(node, modifier) = slotNodes[index]
            val slot = ViewportlInputSlot(container, index, node, modifier)
            slot.index = index
            slots.add(slot)
        }
        addStandardInventorySlots(inventory, 0, 0)
    }

    override fun setCarried(carried: ItemStack) {
        super.setCarried(carried)

    }

    override fun setRemoteCarried(carriedItem: HashedStack) {
        super.setRemoteCarried(carriedItem)
    }

    override fun broadcastChanges() {
        super.broadcastChanges()
        // viewportl syncs the slot values itself (see ValueProviderSyncIndex), so the vanilla container
        // broadcast is suppressed to avoid sending vanilla container-sync packets to the client.
    }

    override fun stillValid(player: Player): Boolean = true

    override fun quickMoveStack(player: Player, slotIndex: Int): ItemStack {
        var clicked = ItemStack.EMPTY
        val slot = this.slots[slotIndex]
        if (slot.hasItem()) {
            val stack = slot.item
            clicked = stack.copy()
            if (slotIndex < container.containerSize) {
                if (!this.moveItemStackTo(stack, container.containerSize, this.slots.size, true)) {
                    return ItemStack.EMPTY
                }
            } else if (!this.moveItemStackTo(stack, 0, container.containerSize, false)) {
                return ItemStack.EMPTY
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY)
            } else {
                slot.setChanged()
            }
        }

        return clicked

    }

}

