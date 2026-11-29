package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.gui.input.TextInputCallback
import com.wolfyscript.viewportl.gui.input.TextInputTabCompleteCallback

/**
 * A [View] that supports slot-based text input (e.g. inventory UIs).
 *
 * Composables that register text input handlers resolve the active view via
 * [LocalView][com.wolfyscript.viewportl.gui.model.LocalView] and check for this interface,
 * since not every view (e.g. client views) supports slot input.
 */
interface SlotInputTarget {

    var onTextInput: TextInputCallback?

    var onTextInputTabComplete: TextInputTabCompleteCallback?

}
