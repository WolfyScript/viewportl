package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl

/**
 * Example for the [ProgressBar] foundation component.
 *
 * The bar fills to a hoisted fraction; clicking the button advances the fraction (wrapping around),
 * and the fill width updates (synced via the fill modifier).
 */
@Composable
fun ProgressBarTest() {
    viewProperties(Key.viewportl("progress_bar")) {
        title("<b>Progress Bar")
        size(8.slots, 5.slots)
    }

    var level by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        ProgressBar(
            Modifier.fillMaxWidth().height(12.dp),
            fraction = { level / 8f },
        )
        Button(onClick = { level = (level + 1) % 9 }) {
            Text(value = { "Advance".deser() })
        }
    }
}