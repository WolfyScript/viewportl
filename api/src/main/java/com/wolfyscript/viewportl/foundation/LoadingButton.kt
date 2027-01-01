package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.*
import net.minecraft.resources.Identifier

/**
 * A button that replaces the Minecraft `LoadingButton`: while [loading] is set it draws the disabled
 * button sprite with the centered loading sprite and ignores clicks; otherwise it behaves like a
 * [Button] rendering [content].
 *
 * The [loading] state is hoisted — the caller owns it and typically sets it while performing some
 * work, so it can be reactive (`remember`/`mutableStateOf`).
 *
 * @param modifier the modifier stack builder applied to the whole button
 * @param loading whether the button is currently in its loading state (hoisted state)
 * @param onClick invoked when clicked (ignored while [loading])
 * @param content the composable rendered inside the button while not loading, in row scope
 */
@Composable
fun LoadingButton(
    modifier: ModifierStackBuilder = Modifier,
    loading: () -> Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .texture(
                { Identifier.withDefaultNamespace(if (loading()) "widget/button_disabled" else "widget/button") },
                focused = { Identifier.withDefaultNamespace(if (loading()) "widget/button_disabled" else "widget/button_highlighted") })
            .defaultMinSize(ButtonDefaults.MinWidth, ButtonDefaults.MinHeight)
            .clickable { if (!loading()) onClick() },
    ) {
        if (loading()) {
            Box(
                Modifier
                    .size(LoadingButtonDefaults.LoadingWidth, LoadingButtonDefaults.LoadingHeight)
                    .texture(Key.minecraft("widget/loading"))
            )
        } else {
            content()
        }
    }
}

/**
 * Defaults of the [LoadingButton], mirroring the Minecraft `LoadingButton` sprite dimensions.
 */
object LoadingButtonDefaults {

    /** The width of the loading sprite in layout units (MC's `LOADING_SPRITE_W`). */
    val LoadingWidth: Dp = 5.dp

    /** The height of the loading sprite in layout units (MC's `LOADING_SPRITE_H`). */
    val LoadingHeight: Dp = 2.dp

}