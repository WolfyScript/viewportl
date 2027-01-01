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
 * Example for the [Slider] foundation component.
 *
 * Drag (or click) the slider handle to change its value: the label above shows the current value
 * (tracked through the slider's `onValueChange` callback)
 */
@Composable
fun SliderTest() {
    viewProperties(Key.viewportl("slider")) {
        title("<b>Slider")
        size(8.slots, 5.slots)
    }

    var value by remember { mutableStateOf(0.5f) }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        Text(Modifier.padding(bottom = 6.dp), value = { "Volume: ${(value * 100).toInt()}%".deser() })
        Slider(
            Modifier.fillMaxWidth(),
            value = { value },
            onValueChange = { value = it },
        )
    }
}