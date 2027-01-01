package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay

/**
 * Example for the [LoadingIndicator] and [LoadingButton] foundation components.
 *
 * Clicking the button starts some "work": the button switches to its loading state (disabled sprite
 * + loading sprite, clicks ignored) and the animated [LoadingIndicator] appears below it. After two
 * seconds the work finishes and both reset.
 */
@Composable
fun LoadingTest() {
    viewProperties(Key.viewportl("loading")) {
        title("<b>Loading")
        size(10.slots, 6.slots)
    }

    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(6000)
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        LoadingButton(loading = { loading }, onClick = { loading = true }) {
            Text(value = { "Do work".deser() })
        }
        if (loading) {
            LoadingIndicator(message = "Loading...".deser())
        }
    }
}