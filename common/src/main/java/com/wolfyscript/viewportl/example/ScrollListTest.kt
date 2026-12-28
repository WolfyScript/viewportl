package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl

/**
 * Example for the [ScrollArea] foundation component.
 *
 * The content (25 buttons) exceeds the view height, so it is scrolled against the viewport
 * with the mouse wheel. The scrolled-out content is clipped and a scrollbar is drawn at the
 * viewport's right edge.
 */
@Composable
fun ScrollListTest() {
    viewProperties(Key.viewportl("scroll_list")) {
        title("<b>Scroll List")
        size(8.slots, 6.slots)
    }

    Box(
        Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(6.dp),
    ) {
        ScrollArea(
            modifier = Modifier
                .padding(4.dp)
        ) {
            Column(Modifier.fillMaxWidth()) {
                for (i in 1..25) {
                    Button(onClick = { }) {
                        Text(value = { "Element $i".deser() })
                    }
                }
            }
        }
    }

}