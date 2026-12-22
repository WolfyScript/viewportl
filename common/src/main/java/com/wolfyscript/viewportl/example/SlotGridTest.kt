package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.foundation.Column
import com.wolfyscript.viewportl.foundation.Row
import com.wolfyscript.viewportl.foundation.Slot
import com.wolfyscript.viewportl.foundation.layout.requiredHeight
import com.wolfyscript.viewportl.foundation.layout.width
import com.wolfyscript.viewportl.gui.model.Store
import com.wolfyscript.viewportl.gui.model.store
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.fillMaxHeight
import com.wolfyscript.viewportl.ui.modifier.fillMaxWidth
import com.wolfyscript.viewportl.ui.modifier.height
import com.wolfyscript.viewportl.ui.modifier.width
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.ui.IntrinsicSize
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.padding
import com.wolfyscript.viewportl.ui.modifier.texture
import net.minecraft.world.item.ItemStack

class SlotGridTestStore : Store() {

    val grid = mutableStateListOf<ItemStackSnapshot>().apply {
        for (i in 0 until 9) {
            add(ItemStack.EMPTY.snapshot())
        }
    }

    fun updateStack(index: Int, stack: ItemStackSnapshot) {
        grid[index] = stack
    }

    fun getStack(index: Int): ItemStackSnapshot {
        if (index < grid.size) {
            return grid[index]
        }
        return ItemStack.EMPTY.snapshot()
    }

}

@Composable
fun SlotGridTest() {
    val store = store(key = Key.viewportl("slot_grid_test")) { SlotGridTestStore() }

    Row(Modifier.requiredHeight(IntrinsicSize.Min).fillMaxWidth().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(4.dp), horizontalArrangement = Arrangement.Center) {
        Column(Modifier.width(IntrinsicSize.Min).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            for (i in 0 until 3) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    for (j in 0 until 3) {
                        Slot(
                            value = { store.getStack(i * 3 + j) },
                            onValueChange = { store.updateStack(i * 3 + j, it) }
                        )
                    }
                }
            }
        }
    }
}