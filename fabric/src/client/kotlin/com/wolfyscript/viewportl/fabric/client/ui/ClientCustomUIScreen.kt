package com.wolfyscript.viewportl.fabric.client.ui

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.viewportl.network.CustomUIClose
import com.wolfyscript.viewportl.network.InvokeInteraction
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.ValuePhase
import com.wolfyscript.viewportl.ui.findTopmostClickable
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.ClickableModifierNode
import com.wolfyscript.viewportl.ui.modifier.ItemDisplayModifierNode
import com.wolfyscript.viewportl.ui.modifier.TextModifierNode
import com.wolfyscript.viewportl.ui.modifier.TextureModifierNode
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import java.awt.Color
import kotlin.math.roundToInt

/**
 * The client screen for a synced custom UI.
 *
 * It draws the laid-out node tree of the [view] (one textured quad per node that
 * carries a [TextureModifierNode], with the focused texture while hovered) and
 * hit-tests mouse clicks with [findTopmostClickable], reporting the clicked node
 * and clickable index to the server via [InvokeInteraction].
 *
 * The tree is read through [ClientRemoteView.withTreeLock], serialized against the
 * payload application and the layout pass.
 */
class ClientCustomUIScreen(
    private val view: ClientRemoteView,
) : Screen(Component.empty()) {

    companion object {
        const val DEBUG: Boolean = true
    }

    val runtimeId: Long = view.runtime.id

    override fun extractRenderState(extractor: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val dimensions = view.properties.dimensions
        val uiWidth = dimensions.width.value.roundToInt()
        val uiHeight = dimensions.height.value.roundToInt()
        if (uiWidth <= 0 || uiHeight <= 0) {
            return
        }

        val x0 = (width - uiWidth) / 2
        val y0 = (height - uiHeight) / 2

        // Panel background
//        extractor.fill(x0, y0, x0 + uiWidth, y0 + uiHeight, 0xFF181818.toInt())

        view.withTreeLock {
            view.phase = ValuePhase.RENDER
            drawNode(extractor, null, Offset.Zero, view.root, x0, y0, mouseX, mouseY)
            view.phase = ValuePhase.NONE
        }

        view.properties.title.component?.let { title ->
            extractor.centeredText(font, title.vanilla(), x0 + uiWidth / 2, y0 - 10, 0xFFFFFFFF.toInt())
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, secondClick: Boolean): Boolean {
        if (event.button() != 1) {
            return false
        }

        val uiWidth = view.properties.dimensions.width.value.roundToInt()
        val uiHeight = view.properties.dimensions.height.value.roundToInt()
        val x0 = (width - uiWidth) / 2
        val y0 = (height - uiHeight) / 2

        val x = Dp((event.x() - x0).toFloat())
        val y = Dp((event.y() - y0).toFloat())

        // The clickable index is derived from the hit node's own modifier stack:
        // the position of the clicked modifier among the node's clickables, in
        // stack order. The server resolves the same address in its model tree.
        val hit = view.withTreeLock {
            val hit = findTopmostClickable(view.root, x, y) ?: return@withTreeLock null
            val clickables = hit.node.modifierStack.modifiers.filterIsInstance<ClickableModifierNode>()
            val clickableIndex = clickables.indexOf(hit.modifier)
            hit.node.id to clickableIndex
        } ?: return false

        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f))
        ClientPlayNetworking.send(InvokeInteraction(runtimeId, hit.first, hit.second, x.value.toInt(), y.value.toInt()))
        return true
    }

    override fun shouldCloseOnEsc(): Boolean = true

    override fun isPauseScreen(): Boolean = false

    override fun onClose() {
        ClientPlayNetworking.send(CustomUIClose(runtimeId))
        super.onClose()
    }

    // -----------------------------------------------------------------
    // Drawing
    // -----------------------------------------------------------------

    private fun drawNode(
        extractor: GuiGraphicsExtractor,
        parentNode: LayoutNode?,
        parentOffset: Offset,
        node: LayoutNode,
        screenOriginX: Int,
        screenOriginY: Int,
        mouseX: Int,
        mouseY: Int,
    ) {
        val nodeOffset = parentOffset + if (parentNode == null) {
            Offset.Zero
        } else {
            node.arranger.innerCoordinateSystem.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero) ?: return
        }


        val textureNode = node.modifierStack.modifiers.filterIsInstance<TextureModifierNode>().lastOrNull()
        if (textureNode != null) {
            val texCoords = node.modifierStack.getClosestCoordinateSystemFor(textureNode) ?: node.arranger.innerCoordinateSystem
            val texOrigin = parentOffset + if (parentNode == null) {
                Offset.Zero
            } else {
                texCoords.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero) ?: return
            }

            val texX = screenOriginX + texOrigin.x.roundToPixels()
            val texY = screenOriginY + texOrigin.y.roundToPixels()
            val w = texCoords.width.roundToPixels()
            val h = texCoords.height.roundToPixels()

            val hovered =
                extractor.containsPointInScissor(
                    mouseX,
                    mouseY
                ) && mouseX in texX until texX + w && mouseY in texY until texY + h
            val location = (if (hovered) textureNode.focused else textureNode.enabled).toMc()
            extractor.blitSprite(RenderPipelines.GUI_TEXTURED, location, texX, texY, w, h, 0xFFFFFFFF.toInt())
        }

        val itemDisplayNode = node.modifierStack.modifiers.filterIsInstance<ItemDisplayModifierNode>().lastOrNull()
        if (itemDisplayNode != null) {
            val itemCoords = node.modifierStack.getClosestCoordinateSystemFor(itemDisplayNode) ?: node.arranger.innerCoordinateSystem
            val itemOrigin = parentOffset + if (parentNode == null) {
                Offset.Zero
            } else {
                itemCoords.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero) ?: return
            }

            itemDisplayNode.stack.value?.let { stack ->
                extractor.item(
                    stack,
                    screenOriginX + itemOrigin.x.roundToPixels(),
                    screenOriginY + itemOrigin.y.roundToPixels(),
                )
            }
        }

        val textNode = node.modifierStack.modifiers.filterIsInstance<TextModifierNode>().lastOrNull()
        if (textNode != null) {
            val textCoords = node.modifierStack.getClosestCoordinateSystemFor(textNode) ?: node.arranger.innerCoordinateSystem
            val textOrigin = parentOffset + if (parentNode == null) {
                Offset.Zero
            } else {
                textCoords.localTo(parentNode.arranger.innerCoordinateSystem, Offset.Zero) ?: return
            }

            extractor.text(font, textNode.value.value ?: Component.empty(), screenOriginX + textOrigin.x.roundToPixels(), screenOriginY + textOrigin.y.roundToPixels(), 0xFFFFFFFF.toInt())
        }

        if (DEBUG) {
            val x: Int = screenOriginX + nodeOffset.x.roundToPixels()
            val y: Int = screenOriginY + nodeOffset.y.roundToPixels()

            // Debug rendering that renders an outline for each node without texture
            extractor.outline(
                x,
                y,
                node.arranger.width.roundToPixels(),
                node.arranger.height.roundToPixels(),
                Color.HSBtoRGB((node.id * 100000 % 1_000_000L) / 1_000_000.0f, 0.8f, 0.8f) and 0x00FFFFFF or (200 shl 24)
            )
        }

        node.forEachChild { child ->
            if (child is LayoutNode) {
                drawNode(extractor, node, nodeOffset, child, screenOriginX, screenOriginY, mouseX, mouseY)
            }
        }
    }

}
