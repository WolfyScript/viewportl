package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.*
import net.kyori.adventure.text.Component
import net.minecraft.resources.Identifier

/**
 * A check-box sprite plus a text [label], toggled by clicking.
 *
 * The checked state is hoisted — the caller owns [checked] and is notified on [onCheckedChange] —
 * so it can be reactive (`remember`/`mutableStateOf`) or a store.
 *
 * @param modifier the modifier stack builder applied to the whole checkbox
 * @param checked whether the checkbox is currently checked (hoisted state)
 * @param onCheckedChange invoked with the new value when clicked
 * @param label the text shown next to the check box
 */
@Composable
fun Checkbox(
    modifier: ModifierStackBuilder = Modifier,
    checked: () -> Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: Component,
) {
    Toggle(modifier, checked, onCheckedChange) {
        Text(Modifier.padding(start = CheckboxDefaults.Spacing), value = { label })
    }
}

/**
 * A generic toggle that replaces the Minecraft `Checkbox` widget with arbitrary [content] next to
 * the check-box sprite (e.g. an icon, a styled label, or a slot).
 *
 * Behaves like [Checkbox]: the [checked] state is hoisted and [onCheckedChange] is invoked on
 * click; the whole row is clickable.
 *
 * @param modifier the modifier stack builder applied to the whole toggle
 * @param checked whether the toggle is currently on (hoisted state)
 * @param onCheckedChange invoked with the new value when clicked
 * @param content the composable shown next to the check-box sprite, in row scope
 */
@Composable
fun Toggle(
    modifier: ModifierStackBuilder = Modifier,
    checked: () -> Boolean,
    onCheckedChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clickable { onCheckedChange(!checked()) },
    ) {
        CheckboxBox(checked)
        content()
    }
}

/**
 * The check-box sprite box: selects one of the four Minecraft checkbox sprites based on the
 * checked state; the hover highlight is handled by the [texture] modifier's `focused` variant.
 */
@Composable
private fun CheckboxBox(checked: () -> Boolean) {
    Box(
        Modifier
            .size(CheckboxDefaults.BoxSize)
            .texture(enabled = {
                Identifier.withDefaultNamespace(if (checked()) "widget/checkbox_selected" else "widget/checkbox")
            }, focused = {
                Identifier.withDefaultNamespace(if (checked()) "widget/checkbox_selected_highlighted" else "widget/checkbox_highlighted")
            })
    )
}

/**
 * Defaults of the [Checkbox]/[Toggle], mirroring the Minecraft `Checkbox` constants.
 */
object CheckboxDefaults {

    /** The size of the check-box sprite in layout units (MC's `getBoxSize`). */
    val BoxSize: Dp = 18.dp

    /** The spacing between the check box and the label in layout units (MC's `SPACING`). */
    val Spacing: Dp = 4.dp

}