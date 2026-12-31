package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.TextureModifierNode
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.resources.Identifier

object TextureDrawer : ClientDrawerType<ClientDrawContext, TextureModifierNode> {

    override fun draw(
        modifier: TextureModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        val hovered = context.isHovered(bounds)
        val location = if (hovered) modifier.focused.value else modifier.enabled.value

        context.extractor.blitSprite(
            GuiPipeline.TEXTURED,
            location ?: Identifier.withDefaultNamespace("missing"),
            context.screenX(bounds),
            context.screenY(bounds),
            context.width(bounds),
            context.height(bounds),
            0xFFFFFFFF.toInt(),
        )
    }
}