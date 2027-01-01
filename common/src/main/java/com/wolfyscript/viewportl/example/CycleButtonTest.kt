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
 * Example for the [CycleButton] foundation component.
 *
 * Clicking the button cycles through the graphics-quality values. The current value is hoisted
 * server-side state and the rendered label updates.
 */
@Composable
fun CycleButtonTest() {
    viewProperties(Key.viewportl("cycle_button")) {
        title("<b>Cycle Button")
        size(8.slots, 5.slots)
    }

    val qualities = remember { listOf("FAST", "FAST+", "FANCY") }
    var quality by remember { mutableStateOf("FANCY") }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        CycleButton(
            values = qualities,
            selected = quality,
            onSelect = { quality = it },
        ) { value ->
            Text(value = { value.deser() })
        }
    }
}