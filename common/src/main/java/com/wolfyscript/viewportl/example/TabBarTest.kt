package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.ui.layout.dp

/**
 * Example for the [TabBar] foundation component.
 */
@Composable
fun TabBarTest() {
    viewProperties(Key.viewportl("tab_bar")) {
        title("<b>Tab Bar")
        size(10.slots, 6.slots)
    }

    val tabs = remember { listOf("Tab A", "Tab B", "Tab C") }
    var selected by remember { mutableStateOf("Tab A") }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        TabBar(
            tabs = tabs,
            selected = selected,
            onSelect = { selected = it },
            tabLabel = { it.deser() },
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Text(value = { selected.deser() })
        }
    }
}