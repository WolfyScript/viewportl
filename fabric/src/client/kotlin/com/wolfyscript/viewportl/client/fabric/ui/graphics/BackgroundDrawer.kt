package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.BackgroundModifierNode
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds

/**
 * Draws the solid-color rectangle of a [BackgroundModifierNode]
 * ([com.wolfyscript.viewportl.ui.modifier.background]) over its pre-calculated bounds.
 */
object BackgroundDrawer : ClientDrawerType<ClientDrawContext, BackgroundModifierNode> {

    override fun draw(
        modifier: BackgroundModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        val x = context.screenX(bounds)
        val y = context.screenY(bounds)
        context.extractor.fill(
            x,
            y,
            x + context.width(bounds),
            y + context.height(bounds),
            modifier.color.value ?: 0x00000000.toInt(),
        )
    }

}