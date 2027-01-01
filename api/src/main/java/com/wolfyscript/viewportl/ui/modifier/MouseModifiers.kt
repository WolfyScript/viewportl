package com.wolfyscript.viewportl.ui.modifier

/**
 * A modifier node that reacts to mouse interactions at its position (clicks, drags and
 * releases): the general mouse-aware node contract, mirrored by
 * [KeyboardInteractionAwareModifierNode] for keyboard input.
 *
 * Nodes implementing this interface participate in the clickable hit-test (see
 * [findTopmostClickable][com.wolfyscript.viewportl.ui.findTopmostClickable]), so screens
 * and interaction handlers route their mouse events through it. The interaction methods
 * take coordinates in the viewport space (the root node's coordinate space) and receive
 * the [PointerEventScope] carrying the click context.
 */
interface MouseInteractionAwareModifierNode : ModifierNode {

    /**
     * Called when the node is clicked at (x, y) (viewport space).
     */
    fun PointerEventScope.onClickInteraction(x: Int, y: Int)

    /**
     * Called while the mouse is moved with a held button (a drag), at (x, y) (viewport
     space). Default no-op: only nodes that start a drag in [onClickInteraction] consume
     it.
     *
     * @return `true` when the drag was consumed (a drag is active on this node)
     */
    fun onDragInteraction(x: Int, y: Int): Boolean = false

    /**
     * Called when a held mouse button is released. Default no-op: only nodes that started
     * a drag in [onClickInteraction] consume it.
     *
     * @return `true` when a drag was active on this node and has now ended
     */
    fun onReleaseInteraction(): Boolean = false

}

/**
 * The receiver scope for click interaction callbacks: the context of the click that
 * [MouseInteractionAwareModifierNode.onClickInteraction] handles.
 */
interface PointerEventScope {

    /** Whether the click was a double click (the second click of a rapid pair). */
    val isDoubleClick: Boolean

    /** Whether the shift modifier was held during the click. */
    val isShiftDown: Boolean

    /** Whether the click used the left mouse button (the button that starts selection drags). */
    val isLeftButton: Boolean

}

/**
 * The [PointerEventScope] implementation screens construct from their mouse events. The
 * context defaults to a plain left click (what interaction handlers without click context,
 * e.g. the InvUI slot handler, use).
 */
class PointerEventScopeImpl(
    override val isDoubleClick: Boolean = false,
    override val isShiftDown: Boolean = false,
    override val isLeftButton: Boolean = true,
) : PointerEventScope