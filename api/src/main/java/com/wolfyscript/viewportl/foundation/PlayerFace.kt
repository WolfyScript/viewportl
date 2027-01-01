package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.playerFace
import com.wolfyscript.viewportl.ui.modifier.size
import net.minecraft.world.item.component.ResolvableProfile

/**
 * A square showing the flat skin face (plus the hat layer) of the player described by [profile],
 * extracted client-side from the player's skin.
 *
 * The face is drawn over a black background ([PlayerFaceDefaults.BackgroundColor]) and fills the square node.
 * [size] fixes the square side (the modifier stack is applied before it, so [modifier] can add padding or backgrounds around the face).
 *
 * @param modifier the modifier stack builder applied around the face
 * @param profile the player profile whose skin face is displayed
 * @param size the square side of the face in layout units
 */
@Composable
fun PlayerFace(
    modifier: ModifierStackBuilder = Modifier,
    profile: ResolvableProfile,
    size: Dp = PlayerFaceDefaults.DefaultSize,
) {
    Box(modifier.size(size, size).playerFace { profile })
}

/**
 * Defaults of the [PlayerFace], mirroring the Minecraft `PlayerFaceWidget` rendering.
 */
object PlayerFaceDefaults {

    /** The square side of a face in layout units (matching MC's `FriendToast` face size). */
    val DefaultSize: Dp = 20.dp

    /** The ARGB color drawn behind the face (MC's `PlayerFaceWidget` black fill, `-16777216`). */
    val BackgroundColor: Int = -16777216

}