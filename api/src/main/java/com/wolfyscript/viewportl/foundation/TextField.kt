package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.text.TextFieldColors
import com.wolfyscript.viewportl.ui.modifier.TextInputModifierDataImpl
import com.wolfyscript.viewportl.ui.modifier.defaultMinSize
import com.wolfyscript.viewportl.ui.modifier.fillMaxSize
import com.wolfyscript.viewportl.ui.modifier.textInput
import com.wolfyscript.viewportl.ui.modifier.textFieldContent
import com.wolfyscript.viewportl.ui.modifier.texture

/**
 * An editable text field.
 *
 * The supported editing behavior mirrors MC's `EditBox`: typing inserts at the cursor and
 * replaces the selection, backspace/delete remove the selection or the adjacent character
 * (Ctrl: whole word), the arrow keys move the cursor (Ctrl: word-wise, Shift: extend the
 * selection), Home/End jump to the ends, clicking places the cursor (double-click selects a
 * word, dragging extends the selection), Ctrl+C/X/V/A copy/cut/paste/select-all, and enter
 * submits ([onSubmit]). // TODO: value is currently synced to the client but unused, sync initial value, then send client value to server.
 *
 * The field sizes to its [modifier] (or [TextFieldDefaults] minimums). Give it an explicit
 * width/height, e.g. `TextField(Modifier.width(100.dp).height(12.dp))`. (A field without an
 * explicit size fills the available width)
 *
 * @param modifier the modifier stack builder applied to the field
 * @param maxLength the maximum text length in characters. Inserts that
 *        would exceed the limit are rejected
 * @param enabled whether the field accepts input. A disabled field is not focused and its text
 *        is drawn in [TextFieldColors.disabledTextColor]
 * @param readOnly whether the field may be focused and its text selected/copied, but not edited.
 * @param masked whether the text is drawn masked (password-style, one mask character per character)
 * @param placeholder the text drawn while the field is empty
 * @param colors the field's styling colors: defaults mirror the Minecraft `EditBox` constants
 * @param onSubmit the callback invoked when the field is submitted (enter pressed) // TODO: Currently each update is send to the server
 * @param onFocusChanged the callback invoked with the new focus state when the field gains or
 *        loses the keyboard focus, server-side (focus itself is tracked client-side)
 */
@Composable
fun TextField(
    modifier: ModifierStackBuilder = Modifier,
    value: () -> String,
    onValueChange: (String) -> Unit,
    maxLength: Int = 0,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    masked: Boolean = false,
    placeholder: () -> String = { "" },
    colors: TextFieldColors = TextFieldDefaults.colors(),
    onSubmit: () -> Unit = {},
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val currentInitialValue = rememberUpdatedState(value)
    val currentPlaceholder = rememberUpdatedState(placeholder)
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    val currentOnSubmit = rememberUpdatedState(onSubmit)
    val currentOnFocusChanged = rememberUpdatedState(onFocusChanged)
    val data = remember(maxLength, enabled, readOnly, masked, colors) {
        TextInputModifierDataImpl(
            value = SyncSlot.local(ValueTypes.STRING, SourceValueProvider { currentInitialValue.value() }),
            placeholder = SyncSlot.local(ValueTypes.STRING, SourceValueProvider { currentPlaceholder.value() }),
            maxLength = maxLength,
            enabled = enabled,
            readOnly = readOnly,
            masked = masked,
            colors = colors,
            onSubmit = { currentOnSubmit.value() },
            onValueChange = { currentOnValueChange.value(it) },
            onFocusChanged = { focused -> currentOnFocusChanged.value(focused) },
        )
    }

    Box(
        modifier = modifier
            .defaultMinSize(TextFieldDefaults.MinWidth, TextFieldDefaults.MinHeight)
            .texture(Key.minecraft("widget/text_field"))
            .textInput(data),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .textFieldContent()
        )
    }

}

/**
 * Defaults of the [TextField], mirroring the Minecraft `EditBox` proportions and colors.
 */
object TextFieldDefaults {

    /** The minimum width of a text field in layout units. */
    val MinWidth: Dp = 60.dp

    /** The minimum height of a text field in layout units. */
    val MinHeight: Dp = 12.dp

    /**
     * The horizontal text inset in layout units: the text, the selection and the caret are
     * inset by this amount on both sides.
     */
    val TextInset: Int = 4

    /**
     * The mask character drawn for masked (password-style) fields.
     */
    const val MaskChar = '*'

    fun colors(
        textColor: Int = 0xFFE0E0E0.toInt(),
        disabledTextColor: Int = 0xFF707070.toInt(),
        placeholderColor: Int = 0xFF555555.toInt(),
        cursorColor: Int = 0xFFE0E0E0.toInt(),
        selectionColor: Int = 0x55FFFFFF,
    ): TextFieldColors = TextFieldColors(
        textColor = textColor,
        disabledTextColor = disabledTextColor,
        placeholderColor = placeholderColor,
        cursorColor = cursorColor,
        selectionColor = selectionColor,
    )

}