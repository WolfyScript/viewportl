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
 * Example for the [Popup] foundation component (the viewportl replacement of the Minecraft
 * `PopupScreen`).
 *
 * Clicking the button opens the popup overlay (drawn on top of the underlying content, centered with
 * the `popup/background` panel). The popup's close button clears the hoisted visibility state.
 */
@Composable
fun PopupTest() {
    viewProperties(Key.viewportl("popup")) {
        title("<b>Popup")
        size(12.slots, 8.slots)
    }

    var showPopup by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        Column(Modifier.fillMaxSize()) {
            Button(onClick = { showPopup = true }) {
                Text(value = { "Open popup".deser() })
            }
        }
        if (showPopup) {
            Popup {
                Text(value = { "<b>Popup title".deser() })
                Text(value = { "This is a popup message.".deser() })
                Button(onClick = { showPopup = false }) {
                    Text(value = { "Close".deser() })
                }
            }
        }
    }
}