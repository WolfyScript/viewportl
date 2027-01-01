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
 * Example for the [SelectionList] foundation component.
 */
@Composable
fun SelectionListTest() {
    viewProperties(Key.viewportl("selection_list")) {
        title("<b>Selection List")
        size(10.slots, 8.slots)
    }

    val items = remember { (1..20).map { "Item $it" } }
    var selected by remember { mutableStateOf<String?>(null) }

    Box(
        Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(6.dp),
    ) {
        SelectionList(
            modifier = Modifier.fillMaxSize(),
            items = { items },
            selected = { selected },
            onSelect = { selected = it },
        ) { item, isSelected ->
            Text(value = { item.deser() })
        }
    }
}