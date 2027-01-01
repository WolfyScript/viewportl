package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.foundation.SliderDefaults
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.SliderModifierNode
import net.minecraft.client.gui.GuiPipeline

/**
 * Draws a [SliderModifierNode][com.wolfyscript.viewportl.ui.modifier.SliderModifierNode].
 */
object SliderDrawer : ClientDrawerType<ClientDrawContext, SliderModifierNode> {

    private val SLIDER_SPRITE = Key.minecraft("widget/slider").toMc()
    private val HANDLE_SPRITE = Key.minecraft("widget/slider_handle").toMc()
    private val HANDLE_HIGHLIGHTED_SPRITE = Key.minecraft("widget/slider_handle_highlighted").toMc()

    override fun draw(modifier: SliderModifierNode, context: ClientDrawContext, bounds: DrawBounds) {
        val extractor = context.extractor
        val x = context.screenX(bounds)
        val y = context.screenY(bounds)
        val width = context.width(bounds)
        val height = context.height(bounds)
        val handleWidth = SliderDefaults.HandleWidth.roundToPixels()

        // Track
        extractor.blitSprite(GuiPipeline.TEXTURED, SLIDER_SPRITE, x, y, width, height)

        // Handle at value * (width - handleWidth) (MC AbstractSliderButton.extractWidgetRenderState)
        val value = (modifier.value.value ?: 0f).coerceIn(0f, 1f)
        val maxHandleX = (width - handleWidth).coerceAtLeast(0)
        val handleX = x + (value * maxHandleX).toInt()
        val handleSprite = if (context.isHovered(bounds)) HANDLE_HIGHLIGHTED_SPRITE else HANDLE_SPRITE
        extractor.blitSprite(GuiPipeline.TEXTURED, handleSprite, handleX, y, handleWidth, height)
    }

}