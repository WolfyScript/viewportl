package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.defaultMinSize
import com.wolfyscript.viewportl.ui.modifier.text

@Composable
fun Text(modifier: ModifierStackBuilder = Modifier, value: () -> net.kyori.adventure.text.Component) {
    Box(
        modifier = modifier
            .defaultMinSize(32.dp, 16.dp)
            .text(value = value)
    )
}
