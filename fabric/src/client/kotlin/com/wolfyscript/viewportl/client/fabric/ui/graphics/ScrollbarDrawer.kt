package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.foundation.ScrollAreaDefaults
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.ScrollModifierNode
import net.minecraft.client.gui.GuiPipeline
import kotlin.math.max

/**
 * Draws the scrollbar of a [ScrollModifierNode][com.wolfyscript.viewportl.ui.modifier.ScrollModifierNode]
 * inside the node's (viewport) draw bounds:
 *
 * - the `widget/scroller_background` track sprite is stretched over the full edge
 * - the `widget/scroller` thumb height is `clamp(track * track / content, minHeight, max(track - 8, minHeight))`
 * - the thumb position is `offset * (track - thumbHeight) / maxScroll` along the track
 * - nothing is drawn when the content fits (nothing to scroll).
 */
object ScrollbarDrawer : ClientDrawerType<ClientDrawContext, ScrollModifierNode> {

    private val SCROLLER_SPRITE = Key.minecraft("widget/scroller").toMc()
    private val SCROLLER_BACKGROUND_SPRITE = Key.minecraft("widget/scroller_background").toMc()

    override fun draw(modifier: ScrollModifierNode, context: ClientDrawContext, bounds: DrawBounds) {
        val extractor = context.extractor
        val width = ScrollAreaDefaults.ScrollbarWidth

        if (modifier.vertical) {
            val trackHeight = bounds.height.roundToPixels()
            val contentHeight = modifier.contentHeight.roundToPixels()
            val maxScroll = contentHeight - trackHeight
            if (maxScroll > 0) {
                val x = context.screenX(bounds) + context.width(bounds) - width
                val y = context.screenY(bounds)

                // Track
                extractor.blitSprite(GuiPipeline.TEXTURED, SCROLLER_BACKGROUND_SPRITE, x, y, width, trackHeight)

                // Thumb (MC AbstractScrollArea.scrollerHeight / scrollBarY)
                val thumbHeight = thumbHeight(trackHeight, contentHeight)
                val offset = (modifier.verticalOffset.value ?: 0f).coerceIn(0f, maxScroll.toFloat())
                val thumbY = (y + (offset * (trackHeight - thumbHeight) / maxScroll).toInt())
                    .coerceIn(y, y + trackHeight - thumbHeight)
                extractor.blitSprite(GuiPipeline.TEXTURED, SCROLLER_SPRITE, x, thumbY, width, thumbHeight)
            }
        }

        if (modifier.horizontal) {
            val trackWidth = bounds.width.roundToPixels()
            val contentWidth = modifier.contentWidth.roundToPixels()
            val maxScroll = contentWidth - trackWidth
            if (maxScroll > 0) {
                val y = context.screenY(bounds) + context.height(bounds) - width
                val x = context.screenX(bounds)

                // Track
                extractor.blitSprite(GuiPipeline.TEXTURED, SCROLLER_BACKGROUND_SPRITE, x, y, trackWidth, width)

                // Thumb
                val thumbWidth = thumbHeight(trackWidth, contentWidth)
                val offset = (modifier.horizontalOffset.value ?: 0f).coerceIn(0f, maxScroll.toFloat())
                val thumbX = x + (offset * (trackWidth - thumbWidth) / maxScroll).toInt()
                    .coerceIn(x, x + trackWidth - thumbWidth)
                extractor.blitSprite(GuiPipeline.TEXTURED, SCROLLER_SPRITE, thumbX, y, thumbWidth, width)
            }
        }
    }

    /**
     * The thumb size for the given track and content size (in pixels), mirroring MC's
     * `AbstractScrollArea.scrollerHeight`: `clamp(track * track / content, minHeight,
     * max(track - 8, minHeight))`.
     */
    private fun thumbHeight(track: Int, content: Int): Int {
        val proportional = if (content > 0) (track.toLong() * track / content).toInt() else track
        return proportional.coerceIn(
            ScrollAreaDefaults.ScrollbarMinHeight,
            max(track - 8, ScrollAreaDefaults.ScrollbarMinHeight),
        )
    }

}