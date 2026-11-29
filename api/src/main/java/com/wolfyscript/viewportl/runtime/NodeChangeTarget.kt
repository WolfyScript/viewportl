package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.ui.LayoutNode

/**
 * A target that is notified when the content of a [node] (its measure policy or modifiers)
 * has changed during composition.
 *
 * Views that sync their composition to a remote viewer use this to detect content
 * changes on nodes that were already sent, and to send an update payload for them.
 * Nodes that have never been sent to the viewer are ignored.
 *
 * This is called from the applier thread during composition, so implementations
 * must not assume it runs on the main thread.
 */
interface NodeChangeTarget {

    fun onNodeContentChanged(node: LayoutNode)

}
