package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.mojang.blaze3d.platform.Window
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.TextModifierNode
import com.wolfyscript.viewportl.ui.modifier.TextScale
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

object TextDrawer : ClientDrawerType<ClientDrawContext, TextModifierNode> {

    override fun draw(
        modifier: TextModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        val minecraft = Minecraft.getInstance()
        val window: Window = minecraft.window
        val scale = modifier.scale.value ?: TextScale.Auto
        val text = modifier.value.value ?: Component.empty()
        with(context.extractor) {
            pose().pushMatrix()
            pose().translate(context.screenX(bounds).toFloat(), context.screenY(bounds).toFloat())
            val size = scale.calculateScale(window.guiScale, context.font.lineHeight, minecraft.isEnforceUnicode)
            if (size > 0) {
                pose().scale(size, size)
            }
            text(
                context.font,
                text,
                0,
                0,
                0xFFFFFFFF.toInt(),
                true
            )
            pose().popMatrix()
        }
    }

}