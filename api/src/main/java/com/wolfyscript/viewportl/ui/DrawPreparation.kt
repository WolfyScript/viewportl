package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.ClientDrawModifierNode
import com.wolfyscript.viewportl.ui.modifier.DrawBounds

/**
 * Calculates and caches the viewport-space geometry of the given [root] node and its subtree:
 * the absolute offset of every node ([NodeArranger.absoluteOffset]), the bounds of every
 * [ClientDrawModifierNode] ([ModifierStack.getDrawBoundsFor]) and the clip bounds of every
 * node that declares a clip ([NodeArranger.clipBounds]).
 *
 * This allows renderers (e.g. the client screen) to draw into the pre-calculated areas instead
 * of re-walking the coordinate system chains every frame.
 *
 * Must be run after a complete measure + placement pass (so all outer positions are final) and
 * serialized with access to the tree (e.g. under the view's tree lock).
 */
fun prepareDrawTree(root: LayoutNode) {
    prepareNode(root, parentInner = null, parentAbsoluteOffset = Offset.Zero)
}

private fun prepareNode(
    node: LayoutNode,
    parentInner: LayoutCoordinates?,
    parentAbsoluteOffset: Offset,
) {
    val nodeAbsoluteOffset = parentAbsoluteOffset + if (parentInner == null) {
        Offset.Zero
    } else {
        // localTo currently never returns null (it falls back to the accumulated offset for
        // chains that do not reach the target), so the offset is always used as-is.
        node.arranger.innerCoordinateSystem.localTo(parentInner, Offset.Zero)
    }

    val arranger = node.arranger
    val modifierStack = node.modifierStack
    if (arranger is NodeArrangerImpl) {
        arranger.absoluteOffset = nodeAbsoluteOffset

        // Resolve the clip declared by a layout modifier of this node (e.g. the viewport of a
        // scroll modifier) to viewport space, exactly like the draw bounds of a
        // ClientDrawModifierNode: relative to the declaring modifier's coordinate system.
        val clipModifier = modifierStack.clipModifier
        val clip = modifierStack.clip
        arranger.clipBounds = if (clipModifier != null && clip != null) {
            val coords = modifierStack.getClosestCoordinateSystemFor(clipModifier)
                ?: node.arranger.innerCoordinateSystem
            val clipOffset = if (parentInner == null) {
                parentAbsoluteOffset
            } else {
                parentAbsoluteOffset + coords.localTo(parentInner, Offset.Zero)
            }
            DrawBounds(clipOffset, clip.width, clip.height)
        } else {
            null
        }
    }

    modifierStack.resetDrawBounds()
    for ((index, modifier) in modifierStack.modifiers.withIndex()) {
        if (modifier !is ClientDrawModifierNode) continue

        // The modifier's coordinate system (if a layout modifier applies to it) hangs off the
        // node's outer coordinate system chain, which is wired as
        // parentInner -> mod0 -> ... -> modN -> nodeInner.
        // The node's inner coordinate system is therefore NOT an ancestor of the modifier's
        // coordinates, so the offset has to be calculated relative to the parent's inner
        // coordinate system (exactly like the original per-frame renderer did).
        val coords = modifierStack.getClosestCoordinateSystemFor(modifier)
            ?: node.arranger.innerCoordinateSystem
        val offset = if (parentInner == null) {
            parentAbsoluteOffset
        } else {
            parentAbsoluteOffset + coords.localTo(parentInner, Offset.Zero)
        }
        modifierStack.setDrawBoundsAt(index, DrawBounds(offset, coords.width, coords.height))
    }

    node.forEachChild { child ->
        if (child is LayoutNode) {
            prepareNode(child, node.arranger.innerCoordinateSystem, nodeAbsoluteOffset)
        }
    }
}