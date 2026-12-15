package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor

/**
 * The per-frame drawing context passed to the registered
 * [ClientDrawerType][com.wolfyscript.viewportl.ui.modifier.ClientDrawerType]s.
 *
 * It carries the state that cannot be pre-calculated at layout time (the graphics
 * extractor, the screen origin of the UI and the current mouse position) and
 * converts the pre-calculated [DrawBounds] into screen coordinates.
 */
class ClientDrawContext(
    val minecraft: Minecraft,
    val extractor: GuiGraphicsExtractor,
    val font: Font,
    val originX: Int,
    val originY: Int,
    val mouseX: Int,
    val mouseY: Int,
) {

    fun screenX(bounds: DrawBounds): Int = originX + bounds.offset.x.roundToPixels()

    fun screenY(bounds: DrawBounds): Int = originY + bounds.offset.y.roundToPixels()

    fun width(bounds: DrawBounds): Int = bounds.width.roundToPixels()

    fun height(bounds: DrawBounds): Int = bounds.height.roundToPixels()

    fun isHovered(bounds: DrawBounds): Boolean =
        extractor.containsPointInScissor(mouseX, mouseY) &&
                mouseX in screenX(bounds) until screenX(bounds) + width(bounds) &&
                mouseY in screenY(bounds) until screenY(bounds) + height(bounds)

}