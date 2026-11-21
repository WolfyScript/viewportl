package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.foundation.Button
import com.wolfyscript.viewportl.foundation.Column
import com.wolfyscript.viewportl.foundation.Icon
import com.wolfyscript.viewportl.foundation.Row
import com.wolfyscript.viewportl.gui.model.Store
import com.wolfyscript.viewportl.gui.model.store
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.fillMaxHeight
import com.wolfyscript.viewportl.ui.modifier.fillMaxWidth
import com.wolfyscript.viewportl.ui.modifier.height
import com.wolfyscript.viewportl.ui.modifier.width
import com.wolfyscript.viewportl.viewportl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal class CounterStore : Store() {

    private val countState = MutableStateFlow(0)
    val count = countState.asStateFlow()

    fun increment() {
        countState.value++
    }

    fun decrement() {
        countState.value--
    }

    fun reset() {
        countState.value = 0
    }

}

/**
 * A simple counter example with a count display and increase and decrease button.
 * The Redstone Icon displays the count and is updated whenever the count value changes.
 */
@Composable
fun Counter() {
    val countStore = store(key = Key.key("viewportl", "counter")) { CounterStore() }
    val count by countStore.count.collectAsState()

    viewProperties(Key.viewportl("counter")) {
        title("<b>Counter")
        size(9.slots, 3.slots)
    }

    Row(
        modifier = Modifier
            .height(3.slots) // limit height to 3 incase Counter is used in a bigger inventory
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(stack = createCounterStack(count))

        Row(Modifier.width(3.slots), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) {
                Button(onClick = { countStore.increment() }) {
                    Icon(stack = ItemStack(Items.CONCRETE.green()).apply {
                        set(DataComponents.CUSTOM_NAME, "<b>Increment".deser().vanilla())
                    }.snapshot())
                }
                Button(onClick = { countStore.decrement() }) {
                    Icon(stack = ItemStack(Items.CONCRETE.red()).apply {
                        set(DataComponents.CUSTOM_NAME, "<b>Decrement".deser().vanilla())
                    }.snapshot())
                }
            }
            if (count != 0) {
                Button(onClick = { countStore.reset() }) {
                    Icon(stack = ItemStack(Items.CONCRETE.cyan()).apply {
                        set(DataComponents.CUSTOM_NAME, "<b>Reset".deser().vanilla())
                    }.snapshot())
                }
            }
        }
    }
}

private fun createCounterStack(count: Int): ItemStackSnapshot {
    return ItemStack(Items.REDSTONE).apply {
        set(DataComponents.CUSTOM_NAME, "<b>Count: $count".deser().vanilla())
    }.snapshot()
}