package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.ClickableModifierNode

/**
 * A successful hit-test: the [node] whose clickable modifier was hit, and the
 * [modifier] that was hit.
 *
 * The caller derives the interaction address from the owner [node]'s id and the
 * modifier's position among the node's clickables. The server uses the same address
 * the to resolve the interaction in its model tree.
 */
data class ClickableHit(
    val node: LayoutNode,
    val modifier: ClickableModifierNode,
)

/**
 * Hit-tests the given point (in the [root] node's layout coordinate space) against the
 * layout tree and returns the topmost clickable under the point as a [ClickableHit],
 * or `null` when no clickable node covers the point.
 *
 * Children are checked in reverse order (later children are drawn on top of earlier
 * ones), and a node's own clickable modifier is only considered when none of its
 * children cover the point.
 */
fun findTopmostClickable(root: Node, x: Dp, y: Dp): ClickableHit? {
    if (root !is LayoutNode) {
        return null
    }
    return findTopmostClickableIn(root, x, y, Offset.Zero, null)
}

private fun findTopmostClickableIn(node: LayoutNode, x: Dp, y: Dp, parentOffset: Offset, parentNode: LayoutNode?): ClickableHit? {
    val nodeOffset = parentOffset + if (parentNode == null) {
        Offset.Zero
    } else {
        node.arranger.innerCoordinateSystem.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero) ?: return null
    }

    for (child in node.children.asReversed()) {
        val hit = findTopmostClickableIn(child, x, y, nodeOffset, node)
        if (hit != null) {
            return hit
        }
    }

    val relativeX = x - nodeOffset.x
    val relativeY = y - nodeOffset.y
    val withinBounds = relativeX.value >= 0f && relativeX.value < node.arranger.width.value &&
        relativeY.value >= 0f && relativeY.value < node.arranger.height.value
    val clickable = if (withinBounds) {
        node.modifierStack.modifiers.filterIsInstance<ClickableModifierNode>().lastOrNull()
    } else {
        null
    }
    return clickable?.let { ClickableHit(node, it) }
}
