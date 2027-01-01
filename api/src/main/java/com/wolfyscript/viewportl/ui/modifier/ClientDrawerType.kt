package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.identifier.viewportl

/**
 * A client-side drawer registered in the `client_drawers` registry
 * (see [com.wolfyscript.viewportl.registry.ViewportlRegistryTypes.clientDrawers]).
 *
 * A drawer renders a [ClientDrawModifierNode] into a client-specific draw context
 * ([C]), e.g. the fabric client's GUI graphics. The [bounds] are pre-calculated by
 * the draw-preparation pass (see `prepareDrawTree`) and cached in viewport space,
 * so drawers do not have to walk the coordinate system chain every frame.
 */
fun interface ClientDrawerType<C, N : ModifierNode> {

    /**
     * Draws the given [modifier] using the pre-calculated [bounds].
     *
     * @param modifier The modifier node to draw.
     * @param context The client-specific draw context.
     * @param bounds The pre-calculated viewport-space bounds of the modifier.
     */
    fun draw(modifier: N, context: C, bounds: DrawBounds)

    /**
     * Extracts tooltip content for the given [modifier], after the whole tree has been drawn.
     *
     * @param modifier The modifier node to extract the tooltip for.
     * @param context The client-specific draw context.
     * @param bounds The pre-calculated viewport-space bounds of the modifier.
     */
    fun tooltip(modifier: N, context: C, bounds: DrawBounds) {
    }

}

/**
 * The pre-calculated viewport-space geometry of a drawable modifier, calculated by
 * the draw-preparation pass and cached on the [ModifierStack].
 */
data class DrawBounds(
    val offset: Offset,
    val width: Dp,
    val height: Dp,
)

/**
 * The fixed registry keys of the built-in client drawers.
 *
 * The built-in drawers are registered by the fabric client module; the keys are
 * shared so that the [ClientDrawModifierNode] implementations in the api module
 * can reference them.
 */
object ClientDrawerKeys {

    val texture = Key.viewportl("drawer/texture")
    val background = Key.viewportl("drawer/background")
    val itemDisplay = Key.viewportl("drawer/item_display")
    val text = Key.viewportl("drawer/text")
    val slotInput = Key.viewportl("drawer/slot_input")
    val scrollbar = Key.viewportl("drawer/scrollbar")
    val textInput = Key.viewportl("drawer/text_input")
    val tooltip = Key.viewportl("drawer/tooltip")
    val slider = Key.viewportl("drawer/slider")
    val playerFace = Key.viewportl("drawer/player_face")

}