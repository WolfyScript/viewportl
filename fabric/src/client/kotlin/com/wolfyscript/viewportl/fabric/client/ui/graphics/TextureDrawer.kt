package com.wolfyscript.viewportl.fabric.client.ui.graphics

import com.wolfyscript.viewportl.fabric.client.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.TextureModifierNode
import net.minecraft.client.renderer.RenderPipelines

object TextureDrawer : ClientDrawerType<ClientDrawContext, TextureModifierNode> {

    override fun draw(
        modifier: TextureModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        val hovered = context.isHovered(bounds)
        val location = (if (hovered) modifier.focused else modifier.enabled).toMc()
        context.extractor.blitSprite(
            RenderPipelines.GUI_TEXTURED,
            location,
            context.screenX(bounds),
            context.screenY(bounds),
            context.width(bounds),
            context.height(bounds),
            0xFFFFFFFF.toInt(),
        )
    }
}