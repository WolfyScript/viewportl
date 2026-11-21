package com.wolfyscript.viewportl.ui.modifier

/**
 * Adds a clickable modifier to this [ModifierStackBuilder], enabling the associated
 * [com.wolfyscript.viewportl.ui.Node] to respond to click events by invoking the provided callback.
 *
 * @param onClick The callback invoked when the node is clicked.
 * @return This [ModifierStackBuilder] with the clickable modifier appended to its data stack.
 */
fun ModifierStackBuilder.clickable(onClick: () -> Unit): ModifierStackBuilder =
    push(ModifierTypes.clickable, ClickableModifierDataImpl(onClick))

interface PointerEventScope

interface ClickableModifier : ModifierData<ClickableModifierNode> {

    val onClick: () -> Unit

}

interface ClickableModifierNode : ModifierNode {

    val onClick: () -> Unit

    fun PointerEventScope.onClickInteraction(x: Int, y: Int)

}

class ClickableModifierDataImpl(
    override val onClick: () -> Unit
) : ClickableModifier {

    override fun create(): ClickableModifierNode {
        return ClickableModifierNodeImpl(onClick)
    }

    override fun update(node: ClickableModifierNode) {

    }

}

class ClickableModifierNodeImpl(override val onClick: () -> Unit) : ClickableModifierNode {

    override fun onAttach() {

    }

    override fun onDetach() {

    }

    override fun PointerEventScope.onClickInteraction(x: Int, y: Int) {
        onClick()
    }

}

class PointerEventScopeImpl() : PointerEventScope {


}