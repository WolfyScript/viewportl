package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.adventure.text
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl
import net.kyori.adventure.text.format.Style
import net.kyori.adventure.text.format.TextDecoration

/**
 * Example for the [TextField] foundation component.
 *
 * Click the field to focus it (client-side focus tracking on the screen), then type: characters
 * are inserted at the (client-side) cursor, backspace deletes, enter submits.
 * The text input gets synced with the server.
 */
@Composable
fun TextFieldTest() {
    viewProperties(Key.viewportl("text_field")) {
        title("<b>Text Field")
        size(10.slots, 5.slots)
    }

    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .texture(Key.minecraft("toast/tutorial"))
            .padding(8.dp)
    ) {
        Text(value = { "Click the field below and type. Enter submits.".deser() })

        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .height(19.dp),
            value = { text },
            onValueChange = { text = it },
            maxLength = 32,
        )

        Text(value = {
            "Filtered: ".text(style = Style.style(TextDecoration.BOLD)).append(text.replace("67", "$!").text(Style.empty()))
        })
    }
}