package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.size
import com.wolfyscript.viewportl.ui.modifier.texture

/**
 * A sized box displaying the given [sprite] texture, stretched to [width] x [height].
 * The image is not clickable and has no hover/press feedback.
 *
 * @param modifier the modifier stack builder applied to the image box (size, position, …)
 * @param sprite the [Key] of the sprite texture to display
 * @param width the display width in layout units
 * @param height the display height in layout units
 */
@Composable
fun Image(
    modifier: ModifierStackBuilder = Modifier,
    sprite: Key,
    width: Dp,
    height: Dp,
) {
    Box(modifier.size(width, height).texture(sprite))
}