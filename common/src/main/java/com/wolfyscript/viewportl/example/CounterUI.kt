package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.gui.model.Store
import com.wolfyscript.viewportl.gui.model.store
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.kyori.adventure.text.Component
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
        size(16.slots, 9.slots)
    }

    Row(
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .texture(Key.minecraft("toast/tutorial"))
            .padding(18.dp)
    ) {
        ItemDisplay(stack = { createCounterStack(count) })
        Text(value = { Component.text("Total Count: $count") })

        Row(Modifier.fillMaxHeight().width(4.slots), Arrangement.Center, Alignment.CenterVertically) {
            Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) {
                Button(
                    onClick = { countStore.increment() }
                ) {
                    ItemDisplay(stack = {
                        ItemStack(Items.CONCRETE.green()).apply {
                            set(DataComponents.CUSTOM_NAME, "<b>Increment".deser().vanilla())
                        }.snapshot()
                    })
                }
                Button(onClick = { countStore.decrement() }) {
                    ItemDisplay(stack = {
                        ItemStack(Items.CONCRETE.red()).apply {
                            set(DataComponents.CUSTOM_NAME, "<b>Decrement".deser().vanilla())
                        }.snapshot()
                    })
                }
            }
            if (count != 0) {
                Button(onClick = { countStore.reset() }) {
                    ItemDisplay(stack = {
                        ItemStack(Items.CONCRETE.cyan()).apply {
                            set(DataComponents.CUSTOM_NAME, "<b>Reset".deser().vanilla())
                        }.snapshot()
                    })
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