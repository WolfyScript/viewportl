package com.wolfyscript.viewportl.ui.text

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

/**
 * The styling colors of a [text field][com.wolfyscript.viewportl.foundation.TextField]
 *
 * - [textColor]: the color of the field text while the field is enabled
 * - [disabledTextColor]: the color of the field text while the field is disabled
 * - [placeholderColor]: the color of the placeholder text while the field is empty
 * - [cursorColor]: the color of the blinking caret
 * - [selectionColor]: the color drawn behind the selected text // TODO: invert text color option
 */
data class TextFieldColors(

    /** The color of the field text while the field is enabled. */
    val textColor: Int,

    /** The color of the field text while the field is disabled. */
    val disabledTextColor: Int,

    /** The color of the placeholder text while the field is empty. */
    val placeholderColor: Int,

    /** The color of the blinking caret. */
    val cursorColor: Int,

    /** The color drawn behind the selected text. */
    val selectionColor: Int,

) {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextFieldColors> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TextFieldColors::textColor,
            ByteBufCodecs.VAR_INT, TextFieldColors::disabledTextColor,
            ByteBufCodecs.VAR_INT, TextFieldColors::placeholderColor,
            ByteBufCodecs.VAR_INT, TextFieldColors::cursorColor,
            ByteBufCodecs.VAR_INT, TextFieldColors::selectionColor,
        ) { textColor, disabledTextColor, placeholderColor, cursorColor, selectionColor ->
            TextFieldColors(textColor, disabledTextColor, placeholderColor, cursorColor, selectionColor)
        }

    }

}