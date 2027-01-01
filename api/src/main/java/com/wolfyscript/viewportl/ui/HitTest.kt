package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.MouseInteractionAwareModifierNode
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.ScrollModifierNode
import com.wolfyscript.viewportl.ui.modifier.SliderModifierNode
import kotlin.math.max
import kotlin.math.min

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
    val modifier: MouseInteractionAwareModifierNode,
)

/**
 * Intersects the given clip bounds, returning `null` when no intersection exists
 * (or either side is `null`, meaning "unclipped").
 */
fun intersectClip(clip: DrawBounds?, inherited: DrawBounds?): DrawBounds? {
    if (clip == null) return inherited
    if (inherited == null) return clip
    val x0 = max(clip.offset.x.value, inherited.offset.x.value)
    val y0 = max(clip.offset.y.value, inherited.offset.y.value)
    val x1 = min(
        clip.offset.x.value + clip.width.value,
        inherited.offset.x.value + inherited.width.value
    )
    val y1 = min(
        clip.offset.y.value + clip.height.value,
        inherited.offset.y.value + inherited.height.value
    )
    if (x1 <= x0 || y1 <= y0) return null
    return DrawBounds(Offset(Dp(x0), Dp(y0)), Dp(x1 - x0), Dp(y1 - y0))
}

/**
 * Hit-tests the given point (in the [root] node's layout coordinate space) against the
 * layout tree and returns the topmost clickable under the point as a [ClickableHit],
 * or `null` when no clickable node covers the point.
 *
 * Children are checked in reverse order (later children are drawn on top of earlier
 * ones), and a node's own clickable modifier is only considered when none of its
 * children cover the point.
 *
 * Clips declared by nodes (e.g. the viewport of a scroll area, see
 * [NodeArranger.clipBounds]) are respected: subtrees outside the active clip are
 * skipped, so content scrolled out of a scroll area cannot capture clicks of nodes
 * outside the area.
 */
fun findTopmostClickable(root: Node, x: Dp, y: Dp): ClickableHit? {
    if (root !is LayoutNode) {
        return null
    }
    return findTopmostClickableIn(root, x, y, Offset.Zero, null, null)
}

private fun findTopmostClickableIn(
    node: LayoutNode,
    x: Dp,
    y: Dp,
    parentOffset: Offset,
    parentNode: LayoutNode?,
    inheritedClip: DrawBounds?,
): ClickableHit? {
    val nodeOffset = parentOffset + if (parentNode == null) {
        Offset.Zero
    } else {
        node.arranger.innerCoordinateSystem.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero)
    }

    val clip = intersectClip(node.arranger.clipBounds, inheritedClip)
    if (clip != null && !clip.contains(x, y)) {
        // The point is outside this node's (inherited) clip: skip the whole subtree.
        return null
    }

    for (child in node.children.asReversed()) {
        val hit = findTopmostClickableIn(child, x, y, nodeOffset, node, clip)
        if (hit != null) {
            return hit
        }
    }

    val relativeX = x - nodeOffset.x
    val relativeY = y - nodeOffset.y
    val withinBounds = relativeX.value >= 0f && relativeX.value < node.arranger.width.value &&
        relativeY.value >= 0f && relativeY.value < node.arranger.height.value
    val clickable = if (withinBounds) {
        node.modifierStack.modifiers.filterIsInstance<MouseInteractionAwareModifierNode>().lastOrNull()
    } else {
        null
    }
    return clickable?.let { ClickableHit(node, it) }
}

fun findTopmostScrollable(root: Node, x: Dp, y: Dp): LayoutNode? {
    if (root !is LayoutNode) {
        return null
    }
    return findTopmostScrollableIn(root, x, y, Offset.Zero, null, null)
}

private fun findTopmostScrollableIn(
    node: LayoutNode,
    x: Dp,
    y: Dp,
    parentOffset: Offset,
    parentNode: LayoutNode?,
    inheritedClip: DrawBounds?,
): LayoutNode? {
    val nodeOffset = parentOffset + if (parentNode == null) {
        Offset.Zero
    } else {
        node.arranger.innerCoordinateSystem.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero)
    }

    val clip = intersectClip(node.arranger.clipBounds, inheritedClip)
    if (clip != null && !clip.contains(x, y)) {
        return null
    }

    for (child in node.children.asReversed()) {
        findTopmostScrollableIn(child, x, y, nodeOffset, node, clip)?.let { return it }
    }

    val relativeX = x - nodeOffset.x
    val relativeY = y - nodeOffset.y
    val withinBounds = relativeX.value >= 0f && relativeX.value < node.arranger.width.value &&
        relativeY.value >= 0f && relativeY.value < node.arranger.height.value
    return if (withinBounds && node.modifierStack.firstOfType(ScrollModifierNode::class) != null) {
        node
    } else {
        null
    }
}

fun findTopmostDraggable(root: Node, x: Dp, y: Dp): LayoutNode? {
    if (root !is LayoutNode) {
        return null
    }
    return findTopmostDraggableIn(root, x, y, Offset.Zero, null, null)
}

private fun findTopmostDraggableIn(
    node: LayoutNode,
    x: Dp,
    y: Dp,
    parentOffset: Offset,
    parentNode: LayoutNode?,
    inheritedClip: DrawBounds?,
): LayoutNode? {
    val nodeOffset = parentOffset + if (parentNode == null) {
        Offset.Zero
    } else {
        node.arranger.innerCoordinateSystem.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero)
    }

    val clip = intersectClip(node.arranger.clipBounds, inheritedClip)
    if (clip != null && !clip.contains(x, y)) {
        return null
    }

    for (child in node.children.asReversed()) {
        findTopmostDraggableIn(child, x, y, nodeOffset, node, clip)?.let { return it }
    }

    val relativeX = x - nodeOffset.x
    val relativeY = y - nodeOffset.y
    val withinBounds = relativeX.value >= 0f && relativeX.value < node.arranger.width.value &&
        relativeY.value >= 0f && relativeY.value < node.arranger.height.value
    return if (withinBounds && node.modifierStack.firstOfType(SliderModifierNode::class) != null) {
        node
    } else {
        null
    }
}

/**
 * Whether the point (in viewport space) is inside the given bounds.
 */
fun DrawBounds.contains(x: Dp, y: Dp): Boolean {
    val relativeX = x - offset.x
    val relativeY = y - offset.y
    return relativeX.value >= 0f && relativeX.value < width.value &&
        relativeY.value >= 0f && relativeY.value < height.value
}