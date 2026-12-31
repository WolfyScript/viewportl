package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.TooltipModifierNode

/**
 * Extracts the tooltip content of a [TooltipModifierNode] while its node is hovered
 * ([com.wolfyscript.viewportl.ui.modifier.tooltip]).
 *
 * It never draws anything — the client's second tooltip pass (`extractTooltips`) calls this after
 * the whole tree has been drawn, and the graphics extractor keeps the first tooltip set for the
 * frame (first-call-wins), so the topmost hovered widget wins. The tooltip is anchored to the mouse
 * position, like the Minecraft widgets.
 */
object TooltipDrawer : ClientDrawerType<ClientDrawContext, TooltipModifierNode> {

    // The tooltip modifier draws nothing itself; it only extracts tooltip content on hover.
    override fun draw(
        modifier: TooltipModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
    }

    override fun tooltip(
        modifier: TooltipModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        if (!context.isHovered(bounds)) {
            return
        }
        val component = modifier.value.value ?: return
        context.extractor.setTooltipForNextFrame(component, context.mouseX, context.mouseY)
    }

}