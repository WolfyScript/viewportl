package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.viewportl.network.CustomUIClose
import com.wolfyscript.viewportl.network.InvokeInteraction
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.findTopmostClickable
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.modifier.ClientDrawModifierNode
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.ClickableModifierNode
import com.wolfyscript.viewportl.ui.modifier.ModifierNode
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import java.awt.Color
import kotlin.math.roundToInt

/**
 * The client screen for a synced custom UI.
 *
 * It draws the laid-out node tree of the [view]: every [ClientDrawModifierNode] in a node's
 * modifier stack is drawn by the client-side [ClientDrawerType] registered under its key
 * (see [ClientDrawers]), into the bounds pre-calculated by the draw-preparation pass.
 * Hit-tests mouse clicks with [findTopmostClickable], reporting the
 * clicked node and clickable index to the server via [InvokeInteraction].
 *
 * The tree is read through [ClientRemoteView.withTreeLock], serialized against the
 * payload application and the layout pass.
 */
class ClientCustomUIScreen(
    private val view: ClientRemoteView,
) : Screen(Component.empty()) {

    companion object {
        const val DEBUG: Boolean = true

        // Bright, distinguishable colours used to outline the pre-calculated draw bounds of
        // the drawable modifiers (cycled by the modifier's index within its node).
        private val DEBUG_DRAW_COLORS = intArrayOf(
            0xFFFF5555.toInt(),
            0xFF55FF55.toInt(),
            0xFF5599FF.toInt(),
            0xFFFFFF55.toInt(),
            0xFFFF55FF.toInt(),
            0xFF55FFFF.toInt(),
        )

        private fun debugColor(index: Int): Int {
            val color = DEBUG_DRAW_COLORS[index % DEBUG_DRAW_COLORS.size]
            return color and 0x00FFFFFF or (200 shl 24)
        }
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
            val context = ClientDrawContext(minecraft, extractor, font, x0, y0, mouseX, mouseY)
            drawNode(view.root, context)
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

    /**
     * Draws the given node and its children (painter's algorithm), drawing every
     * [ClientDrawModifierNode] in the node's modifier stack with its registered drawer
     * and the bounds pre-calculated by the draw-preparation pass.
     */
    private fun drawNode(node: LayoutNode, context: ClientDrawContext) {
        val modifierStack = node.modifierStack
        for ((index, modifier) in modifierStack.modifiers.withIndex()) {
            if (modifier !is ClientDrawModifierNode) continue

            // Skip modifiers whose bounds have not been pre-calculated (yet), e.g. after
            // a structural modifier change and before the next layout pass.
            val bounds = modifierStack.getDrawBoundsFor(modifier) ?: continue

            val drawer = ClientDrawers.drawerFor(modifier.drawerKey)
            if (drawer != null) {
                // The drawer is registered under the modifier's own drawerKey, so the type
                // parameters are guaranteed to match.
                @Suppress("UNCHECKED_CAST")
                (drawer as ClientDrawerType<ClientDrawContext, ModifierNode>).draw(modifier, context, bounds)
            }

            if (Minecraft.getInstance().debugOverlay.showDebugScreen()) {
                // Debug rendering of the pre-calculated draw bounds of this modifier
                context.extractor.outline(
                    context.screenX(bounds),
                    context.screenY(bounds),
                    context.width(bounds),
                    context.height(bounds),
                    debugColor(index),
                )
            }
        }

        if (Minecraft.getInstance().debugOverlay.showDebugScreen())  {
            // Debug rendering of the node's own bounds
            val x: Int = context.originX + node.arranger.absoluteOffset.x.roundToPixels()
            val y: Int = context.originY + node.arranger.absoluteOffset.y.roundToPixels()

            context.extractor.outline(
                x,
                y,
                node.arranger.width.roundToPixels(),
                node.arranger.height.roundToPixels(),
                Color.HSBtoRGB((node.id * 100000 % 1_000_000L) / 1_000_000.0f, 0.8f, 0.8f) and 0x00FFFFFF or (200 shl 24)
            )
        }

        node.forEachChild { child ->
            if (child is LayoutNode) {
                drawNode(child, context)
            }
        }
    }

}