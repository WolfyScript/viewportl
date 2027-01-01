package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.foundation.PlayerFaceDefaults
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.PlayerFaceModifierNode
import net.minecraft.client.gui.components.PlayerFaceExtractor

/**
 * Draws a [PlayerFaceModifierNode][com.wolfyscript.viewportl.ui.modifier.PlayerFaceModifierNode].
 */
object PlayerFaceDrawer : ClientDrawerType<ClientDrawContext, PlayerFaceModifierNode> {

    override fun draw(modifier: PlayerFaceModifierNode, context: ClientDrawContext, bounds: DrawBounds) {
        val extractor = context.extractor
        val x = context.screenX(bounds)
        val y = context.screenY(bounds)
        val width = context.width(bounds)
        val height = context.height(bounds)

        extractor.fill(x, y, x + width, y + height, PlayerFaceDefaults.BackgroundColor)
        val profile = modifier.profile.value ?: return
        PlayerFaceExtractor.extractRenderState(extractor, profile, x, y, minOf(width, height))
    }

}