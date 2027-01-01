package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.client.fabric.mixin.AbstractContainerScreenAccessor
import com.wolfyscript.viewportl.client.fabric.ui.graphics.ViewportlSlotWidget
import com.wolfyscript.viewportl.client.ui.modifier.ClientTextInputModifierNode
import com.wolfyscript.viewportl.network.CustomUIClose
import com.wolfyscript.viewportl.network.InvokeDrag
import com.wolfyscript.viewportl.network.InvokeInteraction
import com.wolfyscript.viewportl.network.InvokeScroll
import com.wolfyscript.viewportl.runtime.slot.ViewportlInputSlot
import com.wolfyscript.viewportl.runtime.slot.ViewportlUIMenu
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.Node
import com.wolfyscript.viewportl.ui.contains
import com.wolfyscript.viewportl.ui.findTopmostClickable
import com.wolfyscript.viewportl.ui.findTopmostDraggable
import com.wolfyscript.viewportl.ui.findTopmostScrollable
import com.wolfyscript.viewportl.ui.intersectClip
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.modifier.*
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.inventory.SlotWidget
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.MenuAccess
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Inventory
import java.awt.Color

/**
 * The client screen for a synced custom UI.
 *
 * It draws the laid-out node tree of the [view]: every [ClientDrawModifierNode] in a node's
 * modifier stack is drawn by the client-side [ClientDrawerType] registered under its key
 * (see [ClientDrawers]), into the bounds pre-calculated by the draw-preparation pass.
 *
 * The tree is read through [ClientRemoteView.withTreeLock], serialized against the
 * payload application and the layout pass.
 */
class ViewportlClientUIScreen(
    private val view: ClientRemoteView,
    val inventory: Inventory,
    val viewportlMenu: ViewportlUIMenu,
) : AbstractContainerScreen<ViewportlUIMenu>(viewportlMenu, inventory, Component.empty()), MenuAccess<ViewportlUIMenu> {

    companion object {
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

        private const val SLOT_SIZE = 18
        private const val INVENTORY_MARGIN = 4
        private const val INVENTORY_PADDING = 12
        private const val INVENTORY_SLOT_OFFSET = INVENTORY_PADDING / 2 + 1
        private const val HOTBAR_TOP_MARGIN = 4
        private const val INVENTORY_WIDTH = 9 * SLOT_SIZE + INVENTORY_PADDING
        private const val INVENTORY_HEIGHT = 3 * SLOT_SIZE + HOTBAR_TOP_MARGIN + SLOT_SIZE + INVENTORY_PADDING

    }

    val runtimeId: Long = view.runtime.id

    /**
     * The y-position with content and inventory height included
     */
    private var totalY: Int = 0
    private var totalHeight: Int = contentHeight + INVENTORY_HEIGHT

    /**
     * The x-position of the custom content
     */
    private var contentX: Int = 0
    private val contentWidth: Int
        get() = view.root.arranger.outerCoordinateSystem.width.roundToPixels()
    private val contentHeight: Int
        get() = view.root.arranger.outerCoordinateSystem.height.roundToPixels()

    /**
     * The x-position of the inventory
     */
    private var inventoryX: Int = 0
    private var inventoryWidth: Int = INVENTORY_WIDTH

    private fun accessor(): AbstractContainerScreenAccessor {
        return this as AbstractContainerScreenAccessor
    }

    private val slotGroups
        get() = accessor().viewportl_getSlotGroups()

    private var isQuickCrafting
        get() = accessor().viewportl_isQuickCrafting()
        set(value) = accessor().viewportl_setIsQuickCrafting(value)

    private val quickCraftingButton
        get() = accessor().viewportl_getQuickCraftingButton()

    private var skipNextRelease
        get() = accessor().viewportl_skipNextRelease()
        set(value) = accessor().viewportl_setSkipNextRelease(value)

    private var doubleClick
        get() = accessor().viewportl_isDoubleClick()
        set(value) = accessor().viewportl_setDoubleClick(value)

    private var lastClickSlotWidget
        get() = accessor().viewportl_getLastClickSlotWidget()
        set(value) = accessor().viewportl_setLastClickSlotWidget(value)

    private fun updatePositionAndSize() {
        totalHeight = contentHeight + INVENTORY_HEIGHT + INVENTORY_MARGIN
        contentX = (width - contentWidth) / 2
        totalY = (height - totalHeight) / 2
        inventoryX = (width - inventoryWidth) / 2
    }

    init {
        view.onDrawPrepared {
            init()
        }
    }

    override fun init() {
        updatePositionAndSize()
        updateSlotWidgets()
    }

    override fun resize(width: Int, height: Int) {
        updatePositionAndSize()
        super.resize(width, height)
    }

    override fun updateSlotWidgets() {
        val slotNodes = mutableListOf<Pair< LayoutNode, SlotInputModifierNode>>()
        collectSlotInputs(view.root, slotNodes)
        menu.setSlotNodes(slotNodes)

        val widgets: MutableList<SlotWidget> = mutableListOf()
        for (slot in viewportlMenu.slots) {
            val widget = if (slot is ViewportlInputSlot) {
                val bounds = slot.node.modifierStack.getDrawBoundsFor(slot.slotNode) ?: continue
                ViewportlSlotWidget(
                    slot,
                    minecraft,
                    contentWidth,
                    contentX + bounds.offset.x.roundToPixels(),
                    totalY + bounds.offset.y.roundToPixels(),
                    SlotWidget.defaultTooltip(minecraft)
                )
            } else {
                SlotWidget(
                    slot,
                    minecraft,
                    inventoryWidth,
                    inventoryX + INVENTORY_SLOT_OFFSET,
                    totalY + contentHeight + INVENTORY_MARGIN + INVENTORY_SLOT_OFFSET,
                    SlotWidget.defaultTooltip(minecraft)
                )
            }
            widgets.add(widget)
        }

        setSlotWidgets(widgets)
    }

    /**
     * Collects all slot input modifiers of the tree (node order, then modifier-stack order).
     */
    private fun collectSlotInputs(node: Node, out: MutableList<Pair<LayoutNode, SlotInputModifierNode>>) {
        val slotNodes = node.modifierStack.modifiers.filterIsInstance<SlotInputModifierNode>()
        for ((index, slotNode) in slotNodes.withIndex()) {
            out.add((node as LayoutNode) to slotNode)
        }
        node.forEachChild { child ->
            collectSlotInputs(child, out)
        }
    }

    override fun extractRenderState(extractor: GuiGraphicsExtractor) {
        if (contentWidth <= 0 || contentHeight <= 0) {
            return
        }

        // Panel background
//        extractor.fill(contentX, totalY, contentX + contentWidth, totalY + contentHeight, 0xFF181818.toInt())

        view.withTreeLock {
            val context =
                ClientDrawContext(minecraft, extractor, font, contentX, totalY, extractor.mouseX(), extractor.mouseY())
            drawNode(view.root, context)
            // Second pass: extract tooltip content after the whole tree has been drawn, so the
            // deferred tooltip renders on top of all drawn content (see extractTooltips)
            extractTooltips(view.root, context)
        }

        view.properties.title.component?.let { title ->
            extractor.centeredText(font, title.vanilla(), contentX + contentWidth / 2, totalY - 10, 0xFFFFFFFF.toInt())
        }

        extractor.blitSprite(
            GuiPipeline.TEXTURED,
            Key.minecraft("recipe_book/overlay_recipe").toMc(),
            inventoryX,
            totalY + contentHeight + INVENTORY_MARGIN,
            INVENTORY_WIDTH,
            INVENTORY_HEIGHT,
            0xFFFFFFFF.toInt(),
        )
        for (group in slotGroups) {
            for (slot in group.children()) {
                if (slot !is ViewportlSlotWidget) {
                    extractor.blitSprite(
                        GuiPipeline.TEXTURED,
                        Key.minecraft("container/slot").toMc(),
                        slot.x,
                        slot.y,
                        slot.width,
                        slot.height
                    )
                }
            }
        }
        extractSlots(extractor)

        extractCarriedItem(extractor)
    }

    override fun hasClickedOutside(mx: Double, my: Double): Boolean {
        return mx < contentX || my < totalY || mx >= contentX + contentWidth || my >= totalY + totalHeight
    }

    override fun mouseClicked(event: MouseButtonEvent, secondClick: Boolean): Boolean {
        val x = Dp((event.x() - contentX).toFloat())
        val y = Dp((event.y() - totalY).toFloat())

        val hit = view.withTreeLock { findTopmostClickable(view.root, x, y) }
        if (hit != null) {
            val textNode = hit.modifier as? ClientTextInputModifierNode
            if (textNode != null) {
                if (textNode.enabled) {
                    val wasFocused = focusedTextInput === textNode
                    if (!wasFocused) {
                        // Switching to another field drops the focus of the previous one (its
                        // node reports OP_CLEAR_FOCUS and drops its selection).
                        clearTextInputFocus()
                    }
                    val scope = PointerEventScopeImpl(
                        isDoubleClick = secondClick,
                        isShiftDown = event.hasShiftDown(),
                        isLeftButton = event.isLeftMouse(),
                    )
                    with(textNode) {
                        scope.onClickInteraction(x.value.toInt(), y.value.toInt())
                    }
                    focusedTextInput = textNode
                    if (!wasFocused) {
                        Minecraft.getInstance().onTextInputFocusChange(this, true)
                    }
                    return true
                }
            } else {
                // Clicking a regular clickable drops the text-field focus (if any)
                clearTextInputFocus()
                Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f, 1f))
                val clickables = hit.node.modifierStack.modifiers.filterIsInstance<MouseInteractionAwareModifierNode>()
                ClientPlayNetworking.send(InvokeInteraction(runtimeId, hit.node.id, clickables.indexOf(hit.modifier), x.value.toInt(), y.value.toInt()))
                return true
            }
        }

        // Clicking a slider starts a drag (client-side drag tracking, like the text focus below):
        // the value jumps to the click position and [mouseDragged]/[mouseReleased] track the drag.
        // The local x is relative to the node's left edge.
        val sliderHit = view.withTreeLock {
            val node = findTopmostDraggable(view.root, x, y) ?: return@withTreeLock null
            Triple(node.id, node.arranger.absoluteOffset.x.value, x.value - node.arranger.absoluteOffset.x.value)
        }
        if (sliderHit != null) {
            clearTextInputFocus()
            draggingSlider = sliderHit.first to sliderHit.second
            ClientPlayNetworking.send(InvokeDrag(runtimeId, sliderHit.first, sliderHit.third))
            return true
        }

        // clicked outside of any clickable node: drop the focus, then the vanilla inventory
        // slot behaviour
        clearTextInputFocus()
        return super.mouseClicked(event, secondClick)
    }

    /**
     * The currently focused text field
     */
    private var focusedTextInput: ClientTextInputModifierNode? = null

    private fun clearTextInputFocus() {
        val focused = focusedTextInput ?: return
        focusedTextInput = null
        focused.setFocus(false)
        Minecraft.getInstance().onTextInputFocusChange(this, false)
    }

    /**
     * Routes typed characters to the focused text field (see
     * [ClientTextInputModifierNode.onCharTyped])
     */
    override fun charTyped(event: CharacterEvent): Boolean {
        val focused = focusedTextInput
        if (focused != null) {
            if (event.isAllowedChatCharacter) {
                focused.onCharTyped(event.codepointAsString())
                return true
            }
            return false
        }
        return super.charTyped(event)
    }

    /**
     * Routes key presses to the focused text field (see
     * [ClientTextInputModifierNode.onKeyPressed]).
     * While a text field is focused, all other keys are consumed (except escape, which closes
     * the screen like in MC) so typing does not trigger hotbar/inventory key handling.
     */
    override fun keyPressed(event: KeyEvent): Boolean {
        val focused = focusedTextInput
        if (focused != null) {
            if (event.isEscape) {
                // let the screen handle escape (close), like MC's EditBox in a screen
                return super.keyPressed(event)
            }
            focused.onKeyPressed(event.shortcutKey(), event.hasControlDownWithQuirk(), event.hasShiftDown())
            return true
        }
        return super.keyPressed(event)
    }

    /**
     * Reports a scroll input to the server // TODO: handle locally on client modifiers
     */
    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        if (scrollY == 0.0) {
            return super.mouseScrolled(x, y, scrollX, scrollY)
        }
        val localX = Dp((x - contentX).toFloat())
        val localY = Dp((y - totalY).toFloat())
        val scrollNode = view.withTreeLock {
            findTopmostScrollable(view.root, localX, localY)?.id
        }
        if (scrollNode != null) {
            ClientPlayNetworking.send(InvokeScroll(runtimeId, scrollNode, scrollY.toFloat()))
            return true
        }
        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    private var draggingSlider: Pair<Long, Float>? = null

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        val focused = focusedTextInput
        if (focused != null && focused.onDragInteraction((event.x() - contentX).toInt(), (event.y() - totalY).toInt())) {
            return true
        }
        val dragging = draggingSlider
        if (dragging != null) {
            val (nodeId, offsetX) = dragging
            val localX = (event.x() - contentX) - offsetX
            ClientPlayNetworking.send(InvokeDrag(runtimeId, nodeId, localX.toFloat()))
            return true
        }
        return super.mouseDragged(event, dx, dy)
    }

    /**
     * Ends the text-selection drag (the focused field's node consumes it) or the slider drag
     * ([draggingSlider]) when the mouse is released. Otherwise the vanilla container-screen
     * release handling runs.
     */
    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        val focused = focusedTextInput
        if (focused != null && focused.onReleaseInteraction()) {
            return true
        }
        if (draggingSlider != null) {
            draggingSlider = null
            return true
        }
        return super.mouseReleased(event)
    }

    override fun shouldCloseOnEsc(): Boolean = true

    override fun isPauseScreen(): Boolean = false

    override fun isInGameUi(): Boolean = true

    override fun onClose() {
        ClientPlayNetworking.send(CustomUIClose(runtimeId))
        clearTextInputFocus()
        hoveredSlot?.onStopHovering()
        minecraft.player!!.closeContainer()
        super.onClose()
    }

    // -----------------------------------------------------------------
    // Drawing
    // -----------------------------------------------------------------

    /**
     * Draws the given node and its children (painter's algorithm), drawing every
     * [ClientDrawModifierNode] in the node's modifier stack with its registered drawer
     * and the bounds pre-calculated by the draw-preparation pass.
     *
     * Clips declared by the node or its ancestors (e.g. the viewport of a scroll area,
     * see [com.wolfyscript.viewportl.ui.layout.NodeArranger.clipBounds]) are intersected
     * with the inherited clip and applied to the extractor's scissor stack around the
     * node's own modifiers and children, so content scrolled out of a clip is not drawn.
     */
    private fun drawNode(node: LayoutNode, context: ClientDrawContext, inheritedClip: DrawBounds? = null) {
        val clip = intersectClip(node.arranger.clipBounds, inheritedClip)
        if (clip != null) {
            context.extractor.enableScissor(
                context.screenX(clip),
                context.screenY(clip),
                context.screenX(clip) + context.width(clip),
                context.screenY(clip) + context.height(clip),
            )
        }
        try {
            drawNodeClipped(node, context, clip)
        } finally {
            if (clip != null) {
                context.extractor.disableScissor()
            }
        }
    }

    private fun drawNodeClipped(node: LayoutNode, context: ClientDrawContext, clip: DrawBounds?) {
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

        if (Minecraft.getInstance().debugOverlay.showDebugScreen()) {
            // Debug rendering of the node's own bounds
            val x: Int = context.originX + node.arranger.absoluteOffset.x.roundToPixels()
            val y: Int = context.originY + node.arranger.absoluteOffset.y.roundToPixels()

            context.extractor.outline(
                x,
                y,
                node.arranger.innerCoordinateSystem.width.roundToPixels(),
                node.arranger.innerCoordinateSystem.height.roundToPixels(),
                Color.HSBtoRGB(
                    (node.id * 100000 % 1_000_000L) / 1_000_000.0f,
                    0.8f,
                    0.8f
                ) and 0x00FFFFFF or (200 shl 24)
            )
        }

        node.forEachChild { child ->
            if (child is LayoutNode) {
                drawNode(child, context, clip)
            }
        }
    }

    /**
     * Extracts tooltip content for every drawable modifier in the tree, in reverse painter's
     * order: children first (they are drawn on top of the node's own modifiers), reversed; the
     * node's own modifiers last, reversed (the last one is drawn on top). The client's graphics
     * extractor keeps the first tooltip set for the frame (first-call-wins), so the topmost
     * modifier under the mouse wins. Extracted after [drawNode] has drawn the whole tree, so the
     * deferred tooltip renders on top of all drawn content.
     */
    private fun extractTooltips(node: LayoutNode, context: ClientDrawContext, inheritedClip: DrawBounds? = null) {
        val clip = intersectClip(node.arranger.clipBounds, inheritedClip)
        if (clip != null) {
            val mouseX = Dp((context.mouseX - context.originX).toFloat())
            val mouseY = Dp((context.mouseY - context.originY).toFloat())
            if (!clip.contains(mouseX, mouseY)) {
                return
            }
        }

        val children = mutableListOf<Node>()
        node.forEachChild { children.add(it) }
        for (child in children.asReversed()) {
            if (child is LayoutNode) {
                extractTooltips(child, context, clip)
            }
        }

        val modifierStack = node.modifierStack
        for (index in modifierStack.modifiers.indices.reversed()) {
            val modifier = modifierStack.modifiers[index]
            if (modifier !is ClientDrawModifierNode) continue

            // Skip modifiers whose bounds have not been pre-calculated (yet), e.g. after
            // a structural modifier change and before the next layout pass.
            val bounds = modifierStack.getDrawBoundsFor(modifier) ?: continue

            val drawer = ClientDrawers.drawerFor(modifier.drawerKey) ?: continue
            @Suppress("UNCHECKED_CAST")
            (drawer as ClientDrawerType<ClientDrawContext, ModifierNode>).tooltip(modifier, context, bounds)
        }
    }

    override fun getMenu(): ViewportlUIMenu = viewportlMenu

}