package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.mojang.blaze3d.platform.Window
import com.mojang.blaze3d.platform.cursor.CursorTypes
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.client.ui.modifier.ClientTextInputModifierNodeImpl
import com.wolfyscript.viewportl.foundation.TextFieldDefaults
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.modifier.*
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.components.TextCursorUtils
import kotlin.math.max
import kotlin.math.min

/**
 * Draws the content of a [TextField][com.wolfyscript.viewportl.foundation.TextField]
 */
object TextFieldContentDrawer : ClientDrawerType<ClientDrawContext, TextFieldContentModifierNode> {

    override fun draw(
        modifier: TextFieldContentModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        // The content modifier is a marker: everything is read from the parent node's text-input modifier
        val input = modifier.resolveInputNode() as? ClientTextInputModifierNodeImpl ?: return

        val minecraft = Minecraft.getInstance()
        val window: Window = minecraft.window
        val font = context.font
        val value = input.localValue.value
        val cursor = input.cursorPos.coerceIn(0, value.length)
        val anchor = input.selectionAnchor.coerceIn(0, value.length)
        val hasSelection = anchor != cursor
        val displayPos = input.displayPos.coerceIn(0, value.length)

        val scale = TextScale.Auto.calculateScale(window.guiScale, font.lineHeight, minecraft.isEnforceUnicode)
        // The text is inset by 4 on both sides
        val inset = TextFieldDefaults.TextInset
        val innerWidth = ((context.width(bounds) - inset * 2) / scale).toInt()

        // Keep the cursor visible (the value can change asynchronously, so this runs each frame).
        input.displayPos = scrollTo(font, value, displayPos, innerWidth, cursor)

        val displayValue = if (input.masked) TextFieldDefaults.MaskChar.toString().repeat(value.length) else value

        val displayed = if (displayPos >= value.length) {
            ""
        } else {
            font.plainSubstrByWidth(displayValue.substring(displayPos), innerWidth)
        }
        val relCursor = cursor - displayPos
        val cursorOnScreen = relCursor >= 0 && relCursor <= displayed.length

        val textColor = if (input.enabled) input.colors.textColor else input.colors.disabledTextColor

        with(context.extractor) {
            pose().pushMatrix()
            val x = context.screenX(bounds)
            val y = context.screenY(bounds)
            val width = context.width(bounds)
            val height = context.height(bounds)
            val yOffset = (height - font.lineHeight) / 2
            pose().translate(
                x.toFloat() + inset,
                y.toFloat() + yOffset + 1
            )
            if (scale > 0) {
                pose().scale(scale, scale)
            }

            // Selection highlight behind the text, with the edges clamped to the displayed range.
            // TODO: MC's textHighlight inverts the text, for custom selection color we need a custom function
            if (hasSelection) {
                val relStart = (min(cursor, anchor) - displayPos).coerceIn(0, displayed.length)
                val relEnd = (max(cursor, anchor) - displayPos).coerceIn(0, displayed.length)
                if (relEnd > relStart) {
                    textHighlight(
                        font.width(displayed.substring(0, relStart)),
                        -1,
                        font.width(displayed.substring(0, relEnd)),
                        font.lineHeight + 1,
                        true
                    )
                }
            }

            // The text (MC draws it in two halves around the cursor for format inversion;
            // the visible portion is drawn in one go here).
            if (displayed.isNotEmpty()) {
                text(font, displayed, 0, 0, textColor, true)
            }

            // The placeholder while the text is empty.
            val placeholder = input.placeholder.value ?: ""
            if (displayed.isEmpty() && placeholder.isNotEmpty()) {
                text(font, placeholder, 0, 0, input.colors.placeholderColor, false)
            }

            if (input.focused && cursorOnScreen && TextCursorUtils.isCursorVisible(System.currentTimeMillis())) {
                val insert = cursor < value.length || (input.maxLength > 0 && value.length >= input.maxLength)
                val caretY = 0
                if (insert) {
                    val caretX = font.width(displayed.substring(0, relCursor))
                    TextCursorUtils.extractInsertCursor(this, caretX, 0, input.colors.cursorColor, font.lineHeight + 1)
                } else {
                    val caretX = font.width(displayed) + 1
                    TextCursorUtils.extractAppendCursor(this, font, caretX, caretY, 0xFFFFFFFF.toInt(), true)
                }
            }
            pose().popMatrix()

            Minecraft.getInstance().textInputManager()
                .setTextInputArea(x + cursor, y, x + cursor + 1, y + height)

            if (context.isHovered(bounds)) {
                requestCursor(if (!input.readOnly) CursorTypes.IBEAM else CursorTypes.NOT_ALLOWED)
            }
        }
    }

    private fun scrollTo(font: Font, value: String, displayPos: Int, innerWidth: Int, pos: Int): Int {
        if (value.isEmpty() || innerWidth <= 0) {
            return displayPos.coerceIn(0, value.length)
        }
        var dp = displayPos.coerceIn(0, value.length)
        val lastPos = font.plainSubstrByWidth(value.substring(dp), innerWidth).length + dp
        if (pos == displayPos) {
            dp -= font.plainSubstrByWidth(value, innerWidth, true).length
        }

        if (pos > lastPos) {
            dp += pos - lastPos
        } else if (pos <= dp) {
            dp = pos
        }
        return dp.coerceIn(0, value.length)
    }

    /**
     * Resolves the [TextInputModifierNode] of the parent node (the field's state and
     * styling), or `null` when this content modifier does not sit directly inside a
     * text field.
     */
    private fun TextFieldContentModifierNode.resolveInputNode(): TextInputModifierNode? {
        val host = (this as TextFieldContentModifierNodeImpl).layoutNode
        return (host.parent as? LayoutNode)?.modifierStack?.firstOfType(TextInputModifierNode::class)
    }

}