package com.wolfyscript.viewportl.ui.modifier

/**
 * A modifier node that reacts to keyboard input while it has the keyboard focus.
 */
interface KeyboardInteractionAwareModifierNode : ModifierNode {

    /**
     * Called when a text character is typed while the node has the keyboard focus.
     *
     * @param char the typed character
     * @return `true` when the character was consumed (inserted/handled)
     */
    fun onCharTyped(char: String): Boolean

    /**
     * Called when a key is pressed while the node has the keyboard focus.
     *
     * @param keyCode the shortcut key code of the pressed key, an SDL key code.
     * @param ctrl whether a control modifier is held
     * @param shift whether the shift modifier is held
     * @return `true` when the key was handled
     */
    fun onKeyPressed(keyCode: Int, ctrl: Boolean, shift: Boolean): Boolean

}