package com.wolfyscript.viewportl.common.gui.inventoryui.rendering

import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.InventoryDrawModifierNode
import com.wolfyscript.viewportl.ui.modifier.InventoryDrawScope
import com.wolfyscript.viewportl.gui.rendering.Renderer

abstract class InvUIRenderer<T : InvUIRenderContext>(val contextType: Class<T>) : Renderer<T> {

    override var requestsNewFrames: Boolean = true

    abstract fun createContext(): T

    abstract fun clearSlots(slots: Collection<Int>)

    /**
     * Renders the given [node]
     */
    override fun render(view: View, node: Node) {
        var startOffset = Offset.Zero
        if (node.parent != null) {
            var current: Node = node
            while (current.parent != null) {
                current = current.parent!!
                startOffset =
                    Offset(startOffset.x + current.arranger.outerPosition.x, startOffset.y + current.arranger.outerPosition.y)
            }
        } else {
            startOffset = node.arranger.outerPosition // Root node usually 0,0
        }
        render(node, startOffset)
    }

    private fun render(node: Node, offset: Offset) {
        val drawMod =
            node.modifierStack.firstOfType(InventoryDrawModifierNode::class) // TODO: support multiple draw modifiers per Node
        val nodeOffset = Offset(
            x = offset.x + node.arranger.outerPosition.x,
            y = offset.y + node.arranger.outerPosition.y
        )
        if (drawMod != null) {
            val scope: InventoryDrawScope =
                subDrawScope(nodeOffset, node.arranger.width.roundToSlots(), node.arranger.height.roundToSlots())

//            scope.clear() // TODO: Move clear to point of node invalidation to prevent bleed into other components that do not rerender
            with(drawMod) {
                scope.draw()
            }
        }

        node.forEachChild {
            render(it, nodeOffset)
        }
    }

    protected abstract fun subDrawScope(offset: Offset, width: Int, height: Int): InventoryDrawScope

}