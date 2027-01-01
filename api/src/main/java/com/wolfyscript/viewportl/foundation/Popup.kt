package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.fillMaxSize
import com.wolfyscript.viewportl.ui.modifier.padding
import com.wolfyscript.viewportl.ui.modifier.texture

/**
 * // TODO: rework and fix this entire thing with sizing, layering, etc.
 * A popup overlay: a full-screen overlay with the
 * Minecraft `popup/background` panel centered on it, in which [content] is laid out as a column.
 *
 * @param modifier the modifier stack builder applied to the popup panel
 * @param content the composable laid out as a column inside the panel
 */
@Composable
fun Popup(
    modifier: ModifierStackBuilder = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier
                .texture(Key.minecraft("popup/background"))
                .padding(all = PopupDefaults.Border),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

/**
 * Defaults of the [Popup], mirroring the Minecraft `PopupScreen` constants.
 */
object PopupDefaults {

    /** The border between the panel content and the `popup/background` sprite edge (MC's `BG_BORDER_WITH_SPACING`). */
    val Border: Dp = 18.dp

}