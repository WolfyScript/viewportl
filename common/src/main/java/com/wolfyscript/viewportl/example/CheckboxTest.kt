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
 * Example for the [Checkbox]/[Toggle] foundation components (the viewportl replacement of the
 * Minecraft `Checkbox` widget).
 *
 * The checked states are hoisted server-side state. Clicking a row toggles it and the check-box
 * sprite updates. The third row shows [Toggle] with arbitrary content instead of a plain label.
 */
@Composable
fun CheckboxTest() {
    viewProperties(Key.viewportl("checkbox_test")) {
        title("<b>Checkboxes")
        size(8.slots, 6.slots)
    }

    var soundEnabled by remember { mutableStateOf(true) }
    var particlesEnabled by remember { mutableStateOf(false) }
    var toggleOn by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        Checkbox(
            checked = { soundEnabled },
            onCheckedChange = { soundEnabled = it },
            label = "Enable sound".deser(),
        )
        Checkbox(
            checked = { particlesEnabled },
            onCheckedChange = { particlesEnabled = it },
            label = "Show particles".deser(),
        )
        Toggle(
            checked = { toggleOn },
            onCheckedChange = { toggleOn = it },
        ) {
            Text(value = { "A toggle with custom content".deser() })
        }
    }
}