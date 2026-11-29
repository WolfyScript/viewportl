package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.defaultMinSize
import com.wolfyscript.viewportl.ui.modifier.drawToSlots
import com.wolfyscript.viewportl.ui.modifier.texture
import com.wolfyscript.viewportl.ui.modifier.textureRaw
import net.minecraft.world.item.Item

@Composable
fun Icon(modifier: ModifierStackBuilder = Modifier, stack: ItemStackSnapshot) {
    Box(
        modifier = modifier
            .defaultMinSize(18.dp, 18.dp)
            .texture(Key.minecraft("friends/reject"))
            .drawToSlots { drawStack(stack = stack) }
    )
}
