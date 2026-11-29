package com.wolfyscript.viewportl.paper.gui.inventorygui.rendering

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.runtime.GuiHolder
import com.wolfyscript.viewportl.runtime.UIRuntime
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.runtime.InventoryViewType
import com.wolfyscript.viewportl.spigotlike.gui.inventoryui.BukkitInventoryGuiHolder
import com.wolfyscript.viewportl.spigotlike.gui.inventoryui.rendering.SpigotLikeInvUIRenderer
import com.wolfyscript.viewportl.viewportl
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class PaperInvUIRenderer() : SpigotLikeInvUIRenderer() {

    override fun onViewInit(runtime: UIRuntime, view: View) {
        initInventory(view, runtime)
    }

    override fun onViewChange(
        runtime: UIRuntime,
        view: View,
    ) {
        initInventory(view, runtime)
    }

    private fun initInventory(view: View, runtime: UIRuntime) {
        val guiHolder: GuiHolder = GuiHolder.of(runtime, view)
        val holder = BukkitInventoryGuiHolder(guiHolder)

        // Paper has direct Adventure support, so use it for better titles!
        inventory = when (view.properties.type.type) {
            InventoryViewType.CHEST -> createInventory(view.properties.dimensions.inventorySize, holder, view.properties.title.component)
            InventoryViewType.DISPENSER -> createInventory(InventoryType.DISPENSER, holder, view.properties.title.component)
            InventoryViewType.DROPPER -> createInventory(InventoryType.DROPPER, holder, view.properties.title.component)
            InventoryViewType.HOPPER -> createInventory(InventoryType.HOPPER, holder, view.properties.title.component)
        }
        holder.setActiveInventory(inventory)
        if (inventory != null) {
            ScafallProvider.get().scheduler.sync(ScafallProvider.get()) {
                runtime.viewers.forEach {
                    Bukkit.getPlayer(it)?.openInventory(inventory!!)
                }
            }
        }
    }

    private fun createInventory(type: InventoryType, holder: InventoryHolder, title: Component?): Inventory {
        if (title != null) {
            return Bukkit.createInventory(holder, type, title)
        }
        return Bukkit.createInventory(holder, type)
    }

    private fun createInventory(size: Int, holder: InventoryHolder, title: Component?): Inventory {
        if (title != null) {
            return Bukkit.createInventory(holder, size, title)
        }
        return Bukkit.createInventory(holder, size)
    }

}