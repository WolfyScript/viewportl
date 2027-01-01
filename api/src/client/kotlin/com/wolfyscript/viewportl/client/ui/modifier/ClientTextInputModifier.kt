package com.wolfyscript.viewportl.client.ui.modifier

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.wolfyscript.viewportl.foundation.TextFieldDefaults
import com.wolfyscript.viewportl.network.InvokeTextInput
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.text.TextFieldColors
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.util.StringUtil
import net.minecraft.util.Util
import kotlin.math.abs
import kotlin.math.floor

/**
 * The client-side [TextInputModifierNode] variant.
 *
 * The client environment produces this variant for wire-decoded modifier data (see
 * [TextInputModifier.clientNodeFactory]). Interactions live here because they are client-side:
 * focus, the cursor and the selection are client state, and the input value is sent to the server.
 */
interface ClientTextInputModifierNode :
    TextInputModifierNode,
    MouseInteractionAwareModifierNode,
    KeyboardInteractionAwareModifierNode {

    /**
     * The cursor position (character index into the text).
     */
    var cursorPos: Int

    /**
     * The index of the first displayed character, maintained so the cursor and the selection edges stay visible.
     */
    var displayPos: Int

    var selectionAnchor: Int

}

/**
 * The client-side [TextInputModifierNode] implementation: extends the server node and adds
 * the interaction handlers, reporting every value update to the server.
 */
class ClientTextInputModifierNodeImpl(
    value: ValueProvider<String>,
    val localValue: MutableState<String>,
    placeholder: ValueProvider<String>,
    maxLength: Int,
    enabled: Boolean,
    readOnly: Boolean,
    masked: Boolean,
    colors: TextFieldColors,
    onValueChange: (String) -> Unit,
    onSubmit: (() -> Unit)?,
    onFocusChanged: ((Boolean) -> Unit)?,
) : TextInputModifierNodeImpl(
    value, placeholder, maxLength, enabled, readOnly, masked, colors,
    onValueChange, onSubmit, onFocusChanged,
), ClientTextInputModifierNode {

    companion object {

        // SDL key codes: Letters are their lower-case ASCII code
        // navigation keys are the 0x40000000 | HID range.

        private const val KEY_RETURN = 13
        private const val KEY_KP_ENTER = 271
        private const val KEY_BACKSPACE = 8
        private const val KEY_DELETE = 127
        private const val KEY_HOME = 1073741898
        private const val KEY_END = 1073741901
        private const val KEY_RIGHT = 1073741903
        private const val KEY_LEFT = 1073741904
        private const val KEY_A = 97
        private const val KEY_C = 99
        private const val KEY_V = 118
        private const val KEY_X = 120

        fun create(data: TextInputModifierDataImpl, layoutNode: LayoutNode): ClientTextInputModifierNode {
            val view = layoutNode.view
            return ClientTextInputModifierNodeImpl(
                value = data.value.resolveProvider(view),
                localValue = mutableStateOf(""),
                placeholder = data.placeholder.resolveProvider(view),
                maxLength = data.maxLength,
                enabled = data.enabled,
                readOnly = data.readOnly,
                masked = data.masked,
                colors = data.colors,
                onValueChange = data.onValueChange,
                onSubmit = data.onSubmit,
                onFocusChanged = data.onFocusChanged,
            )
        }

    }

    override var cursorPos: Int = 0

    override var displayPos: Int = 0

    override var selectionAnchor: Int = 0

    /**
     * Whether a left-button selection drag is active (started in [onClickInteraction],
     * extended in [onDragInteraction], ended in [onReleaseInteraction]).
     */
    private var dragging = false

    /**
     * Reports a text-input update to the server
     *
     * @see com.wolfyscript.viewportl.network.InvokeTextInput
     */
    private fun report(op: Int, data: String) {
        val nodeId = layoutNode.id
        ClientPlayNetworking.send(InvokeTextInput(view.runtime.id, nodeId, op, data))
    }

    // TODO: replace with Modifier that listens to layout changes and updates the offset and other measured values for this modifier
    /**
     * The node's viewport-space x offset and width: the click x (viewport space) is converted
     * to node-local coordinates for the click-to-character mapping with the offset.
     */
    private fun nodeOffsetX(): Float = layoutNode.arranger.absoluteOffset.x.value

    private fun nodeWidth(): Float = layoutNode.arranger.width.value

    override fun setFocus(focused: Boolean) {
        if (this.focused == focused) {
            return
        }
        this.focused = focused
        if (!focused) {
            // MC drops the selection when the field loses the focus
            selectionAnchor = cursorPos
        }
        // Report the focus change instead of invoking a callback
        report(
            if (focused) TextInputModifier.OP_SET_FOCUS else TextInputModifier.OP_CLEAR_FOCUS,
            "",
        )
    }

    override fun PointerEventScope.onClickInteraction(x: Int, y: Int) {
        if (!enabled) {
            return
        }
        val text = localValue.value
        if (!focused) {
            // Focusing an unfocused field moves the cursor to the end of the text (MC's
            // EditBox.onClick) and reports the focus change (OP_SET_FOCUS).
            cursorPos = text.length
            selectionAnchor = cursorPos
            setFocus(true)
        }
        // Place the cursor at the click position: a plain click collapses the selection
        // (shift extends it), a double click selects the word at the position.
        placeCursorAt(x - nodeOffsetX(), doubleClick = isDoubleClick, extendSelection = isShiftDown)
        if (isLeftButton) {
            // Holding the left button drags the selection (MC's EditBox.onDrag).
            dragging = true
        }
    }

    override fun onDragInteraction(x: Int, y: Int): Boolean {
        if (!dragging) {
            return false
        }
        // Extend the selection to the drag position (the anchor stays at the click position).
        val text = localValue.value
        cursorPos = findClickedPositionInText(x - nodeOffsetX(), text)
        return true
    }

    override fun onReleaseInteraction(): Boolean {
        if (!dragging) {
            return false
        }
        dragging = false
        return true
    }

    override fun onCharTyped(char: String): Boolean {
        if (!enabled || readOnly) {
            return false
        }
        insertText(char)
        return true
    }

    /**
     * Routes a key press: backspace/delete remove the selection
     * or the adjacent character (Ctrl: the whole word), the arrow keys move the cursor
     * (Ctrl: word-wise, Shift: extend the selection), Home/End jump to the ends, Ctrl+C/X/V/A
     * copy/cut/paste/select-all and enter submits ([TextInputModifier.OP_SUBMIT]).
     */
    override fun onKeyPressed(keyCode: Int, ctrl: Boolean, shift: Boolean): Boolean {
        val text = localValue.value
        val editable = enabled && !readOnly
        when (keyCode) {
            KEY_RETURN, KEY_KP_ENTER -> report(TextInputModifier.OP_SUBMIT, text)
            // delete the selection or the character before the cursor (Ctrl: the word)
            KEY_BACKSPACE -> if (editable) deleteChars(-1, ctrl)
            // delete the selection or the character at the cursor (Ctrl: the word)
            KEY_DELETE -> if (editable) deleteChars(1, ctrl)
            // move the cursor to the start (Shift: extend the selection)
            KEY_HOME -> moveCursorTo(0, shift)
            // move the cursor to the end (Shift: extend the selection)
            KEY_END -> moveCursorTo(text.length, shift)
            // move the cursor one character (Ctrl: to the next word start)
            KEY_RIGHT -> {
                val pos = if (ctrl) {
                    getWordPosition(text, cursorPos, 1)
                } else {
                    Util.offsetByCodepoints(text, cursorPos, 1)
                }
                moveCursorTo(pos, shift)
            }
            // move the cursor one character (Ctrl: to the previous word start)
            KEY_LEFT -> {
                val pos = if (ctrl) {
                    getWordPosition(text, cursorPos, -1)
                } else {
                    Util.offsetByCodepoints(text, cursorPos, -1)
                }
                moveCursorTo(pos, shift)
            }

            else -> when {
                // Ctrl+letter shortcuts (MC's isSelectAll/isCopy/isPaste/isCut: control held,
                // shift not held — alt is not part of the neutral key contract)
                ctrl && !shift && keyCode == KEY_A -> {
                    // Select all (MC: move the cursor to the end, the anchor to the start)
                    moveCursorTo(text.length, false)
                    selectionAnchor = 0
                }

                ctrl && !shift && keyCode == KEY_C ->
                    Minecraft.getInstance().keyboardHandler.clipboard = getHighlighted(text)

                ctrl && !shift && keyCode == KEY_V ->
                    if (editable) insertText(Minecraft.getInstance().keyboardHandler.clipboard)

                ctrl && !shift && keyCode == KEY_X -> {
                    Minecraft.getInstance().keyboardHandler.clipboard = getHighlighted(text)
                    if (editable) insertText("")
                }

                else -> return false
            }
        }
        return true
    }

    /**
     * Inserts [text] at the cursor, replacing the selection: the
     * full replacement text is computed locally and reported via
     * [TextInputModifier.OP_INSERT][TextInputModifier.Companion.OP_INSERT].
     * Inserts that would exceed [maxLength] are rejected.
     */
    private fun insertText(text: String) {
        val current = localValue.value
        val cursor = cursorPos.coerceIn(0, current.length)
        val anchor = selectionAnchor.coerceIn(0, current.length)
        val filtered = StringUtil.filterText(text)
        val start = minOf(cursor, anchor)
        val end = maxOf(cursor, anchor)
        val updated = StringBuilder(current).replace(start, end, filtered).toString()
        if (maxLength > 0 && updated.length > maxLength) {
            return
        }
        cursorPos = start + filtered.length
        selectionAnchor = cursorPos
        localValue.value = updated
        report(TextInputModifier.OP_INSERT, updated)
    }

    /**
     * Deletes text: the selection is deleted when there is one, otherwise the character
     * (or, with [wholeWord], the word) before/after the cursor ([dir] `-1`: backspace, `1`: delete).
     */
    private fun deleteChars(dir: Int, wholeWord: Boolean) {
        val current = localValue.value
        if (current.isEmpty()) {
            return
        }
        val cursor = cursorPos.coerceIn(0, current.length)
        if (selectionAnchor != cursor) {
            // a selection exists: delete it
            insertText("")
            return
        }
        val target = if (wholeWord) {
            getWordPosition(current, cursor, dir)
        } else {
            Util.offsetByCodepoints(current, cursor, dir)
        }
        val start = minOf(target, cursor)
        val end = maxOf(target, cursor)
        if (start == end) {
            return
        }
        cursorPos = start
        selectionAnchor = start
        if (dir < 0) {
            val newText = when {
                end > start -> current.removeRange(start, end)
                cursor > 0 -> current.removeRange(cursor - 1, cursor)
                else -> ""
            }
            localValue.value = newText
            report(TextInputModifier.OP_BACKSPACE, newText)
        } else {
            val newText = when {
                end > start -> current.removeRange(start, end)
                cursor < current.length -> current.removeRange(cursor, cursor + 1)
                else -> ""
            }
            localValue.value = newText
            report(TextInputModifier.OP_DELETE, newText)
        }
    }

    /**
     * Moves the cursor to [pos] (clamped to the text length):
     * without [extendSelection] the selection collapses to the new cursor, with it the
     * selection is extended from the current anchor.
     */
    private fun moveCursorTo(pos: Int, extendSelection: Boolean) {
        cursorPos = pos.coerceIn(0, localValue.value.length)
        if (!extendSelection) {
            selectionAnchor = cursorPos
        }
    }

    /**
     * The selected text: the substring between the cursor and
     * the selection anchor, empty when the selection is collapsed.
     */
    private fun getHighlighted(value: String): String {
        val cursor = cursorPos.coerceIn(0, value.length)
        val anchor = selectionAnchor.coerceIn(0, value.length)
        return value.substring(minOf(cursor, anchor), maxOf(cursor, anchor))
    }

    /**
     * The start of the word [dir] steps away from [from]
     * (space-delimited words. spaces around the word are stripped).
     */
    private fun getWordPosition(value: String, from: Int, dir: Int): Int {
        var result = from
        val reverse = dir < 0
        repeat(abs(dir)) {
            if (!reverse) {
                val space = value.indexOf(' ', result)
                if (space == -1) {
                    result = value.length
                } else {
                    result = space
                    while (result < value.length && value[result] == ' ') {
                        result++
                    }
                }
            } else {
                while (result > 0 && value[result - 1] == ' ') {
                    result--
                }
                while (result > 0 && value[result - 1] != ' ') {
                    result--
                }
            }
        }
        return result
    }

    /**
     * Places the cursor at the click position: a plain click moves
     * the cursor there (collapsing the selection, unless [extendSelection]), a double click
     * selects the word at the position. [clickX] is node-local.
     */
    private fun placeCursorAt(clickX: Float, doubleClick: Boolean, extendSelection: Boolean) {
        val text = localValue.value
        if (doubleClick) {
            val clicked = findClickedPositionInText(clickX, text)
            moveCursorTo(getWordPosition(text, clicked, -1), false)
            moveCursorTo(getWordPosition(text, clicked, 1), true)
            return
        }
        moveCursorTo(findClickedPositionInText(clickX, text), extendSelection)
    }

    /**
     * Maps a click x (node-local) to a character index of the field's text
     */
    private fun findClickedPositionInText(clickX: Float, value: String): Int {
        // Measure the text that is actually drawn: for masked fields the mask (see
        // TextFieldDefaults.MaskChar), so the caret lands where the user clicked.
        val drawnValue = if (masked) {
            TextFieldDefaults.MaskChar.toString().repeat(value.length)
        } else {
            value
        }
        val minecraft = Minecraft.getInstance()
        val font = minecraft.font
        val scale = TextScale.Auto.calculateScale(
            minecraft.window.guiScale,
            font.lineHeight,
            minecraft.isEnforceUnicode
        )
        val inset = TextFieldDefaults.TextInset
        val innerWidth = ((nodeWidth() - inset * 2) / scale).toInt()
        val positionInText = floor((clickX - inset) / scale).toInt().coerceIn(0, innerWidth)
        val displayPos = this.displayPos.coerceIn(0, value.length)
        val displayed = if (displayPos >= value.length) {
            ""
        } else {
            font.plainSubstrByWidth(drawnValue.substring(displayPos), positionInText)
        }
        return (displayPos + displayed.length).coerceIn(0, value.length)
    }


}