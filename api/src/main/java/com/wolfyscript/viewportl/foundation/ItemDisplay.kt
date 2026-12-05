package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.drawToSlots
import com.wolfyscript.viewportl.ui.modifier.itemDisplay
import com.wolfyscript.viewportl.ui.modifier.size

@Composable
fun ItemDisplay(modifier: ModifierStackBuilder = Modifier, stack: () -> ItemStackSnapshot) {
    Box(
        modifier = modifier
            .size(16.dp, 16.dp)
            .itemDisplay { stack().unwrap() }
            .drawToSlots { drawStack(stack = stack()) }
    )
}
