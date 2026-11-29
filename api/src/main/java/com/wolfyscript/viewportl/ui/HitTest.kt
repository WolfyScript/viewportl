package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.ClickableModifierNode

/**
 * Hit-tests the given point (in the [root] node's layout coordinate space) against the
 * layout tree and returns the topmost [ClickableModifierNode] under the point, or `null`
 * when no clickable node covers the point.
 *
 * Children are checked in reverse order (later children are drawn on top of earlier
 * ones), and a node's own clickable modifier is only considered when none of its
 * children cover the point.
 *
 * The point must be expressed in the same layout units ([Dp]) as the tree's placement
 * data; callers (e.g. the client screen) convert from pixels to layout units.
 */
fun findTopmostClickable(root: Node, x: Dp, y: Dp): ClickableModifierNode? {
    if (root !is LayoutNode) {
        return null
    }
    return findTopmostClickableIn(root, x, y, Offset.Zero)
}

private fun findTopmostClickableIn(node: LayoutNode, x: Dp, y: Dp, parentOffset: Offset): ClickableModifierNode? {
    val nodeOffset = parentOffset + node.arranger.outerPosition

    // Topmost first: later children are drawn on top of earlier ones
    for (child in node.children.asReversed()) {
        val hit = findTopmostClickableIn(child, x, y, nodeOffset)
        if (hit != null) {
            return hit
        }
    }

    // The node itself is hit when the point is within its bounds and it carries
    // a clickable modifier
    val relativeX = x - nodeOffset.x
    val relativeY = y - nodeOffset.y
    val withinBounds = relativeX.value >= 0f && relativeX.value < node.arranger.width.value &&
        relativeY.value >= 0f && relativeY.value < node.arranger.height.value
    return if (withinBounds) {
        node.modifierStack.modifiers.filterIsInstance<ClickableModifierNode>().lastOrNull()
    } else {
        null
    }
}
