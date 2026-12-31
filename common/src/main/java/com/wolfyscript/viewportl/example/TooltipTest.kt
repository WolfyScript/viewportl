package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.ui.layout.dp

/**
 * Example for the [Tooltip] foundation component (the viewportl replacement of the Minecraft
 * `Tooltip`/`WidgetTooltipHolder` widgets).
 *
 * Hovering the button shows its tooltip (synced, server-authoritative). The tooltip is anchored to
 * the mouse position and rendered by the client's hover tooltip pass.
 */
@Composable
fun TooltipTest() {
    viewProperties(Key.viewportl("tooltip_test")) {
        title("<b>Tooltip")
        size(8.slots, 5.slots)
    }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        Tooltip(tooltipText = { "This is a tooltip!".deser() }) {
            Button(onClick = { }) {
                Text(value = { "Hover me".deser() })
            }
        }
    }
}