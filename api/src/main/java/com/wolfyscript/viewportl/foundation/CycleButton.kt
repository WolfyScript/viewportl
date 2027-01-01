package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder

/**
 * // TODO: Solve flickering and recomposition
 *
 * A cycle button that replaces the Minecraft `AbstractCycleButton`/`CycleButton`/
 * `SpriteIconCycleButton` widgets: clicking it advances through a list of [values] and renders the
 * current value via [content].
 *
 * The current value is hoisted — the caller owns [selected] and is notified on [onSelect] — so it
 * can be reactive (`remember`/`mutableStateOf`) or a store. Clicking cycles to the next value
 * (wrapping around); [content] renders whatever the caller wants for the current value (text via
 * [Text], an icon via [ItemDisplay], …), which covers both the text and sprite-icon cycle buttons.
 *
 * Scrolling to cycle (MC's `mouseScrolled`) and the alternate (alt-down) value list are not
 * implemented yet — clicking cycles.
 *
 * @param modifier the modifier stack builder applied to the whole button
 * @param values the list of values to cycle through; must not be empty
 * @param selected the currently selected value (hoisted state)
 * @param onSelect invoked with the next value when clicked
 * @param content renders the current value
 */
@Composable
fun <V> CycleButton(
    modifier: ModifierStackBuilder = Modifier,
    values: List<V>,
    selected: V,
    onSelect: (V) -> Unit,
    content: @Composable (V) -> Unit,
) {
    Button(modifier, onClick = {
        val index = values.indexOf(selected)
        if (values.isNotEmpty()) {
            onSelect(values[(index + 1) % values.size])
        }
    }) {
        content(selected)
    }
}