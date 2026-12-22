package com.wolfyscript.viewportl.client.fabric.ui.graphics

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.resources.Identifier
import net.minecraft.world.inventory.Slot

class ViewportlSlotWidget(
    slot: Slot,
    minecraft: Minecraft,
    containerWidth: Int,
    leftPos: Int,
    topPos: Int,
    tooltipProvider: TooltipProvider,
) : SlotWidget(
    slot,
    minecraft,
    containerWidth,
    leftPos + 1,
    topPos + 1,
    tooltipProvider
) {

    override fun extractWidgetRenderState(graphics: GuiGraphicsExtractor) {
        super.extractWidgetRenderState(graphics)
    }

    override fun extractSlotHighlight(graphics: GuiGraphicsExtractor, highlightSprite: Identifier) {
        super.extractSlotHighlight(graphics, highlightSprite)
    }

    override fun extractTooltipForNextRenderPass(graphics: GuiGraphicsExtractor) {
        super.extractTooltipForNextRenderPass(graphics)
    }

    override fun setPosition(x: Int, y: Int) {
        super.setPosition(x, y)
    }

}