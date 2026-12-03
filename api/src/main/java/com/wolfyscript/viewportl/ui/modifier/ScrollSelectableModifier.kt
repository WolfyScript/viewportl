package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode

/**
 * Applies a scroll-selectable modifier to the modifier stack, allowing to select an item by scrolling and submitting the selection by right-clicking.
 * In inventory UIs these are based on bundles.
 *
 * @param onSubmit Callback invoked when an item is selected, receiving the index of the selected item.
 * @return The same [ModifierStackBuilder] with the [ScrollSelectableModifierDataImpl] pushed onto the stack, allowing further chaining.
 */
fun ModifierStackBuilder.scrollSelect(onSubmit: (selectedItem: Int) -> Unit): ModifierStackBuilder =
    push(ModifierTypes.scrollSelect, ScrollSelectableModifierDataImpl(onSubmit))

internal fun Registry<ModifierType<*, *>>.registerScrollSelectableModifier() {
    register(
        ModifierTypes.scrollSelect.key.key,
        createModifierType(
            ScrollSelectableModifier::class.java,
            ScrollSelectableModifierNode::class.java
        )
    )
}

interface ScrollSelectableModifier : ModifierData<ScrollSelectableModifierNode> {

    val onSubmit: (selectedItem: Int) -> Unit

}

interface ScrollSelectableModifierNode : ModifierNode {

    val onSubmit: (selectedItem: Int) -> Unit

}

class ScrollSelectableModifierDataImpl(
    override val onSubmit: (selectedItem: Int) -> Unit
) : ScrollSelectableModifier {

    override fun create(layoutNode: LayoutNode): ScrollSelectableModifierNode {
        return ScrollSelectableModifierNodeImpl(onSubmit)
    }

    override fun update(node: ScrollSelectableModifierNode) {
    }

}

class ScrollSelectableModifierNodeImpl(override val onSubmit: (selectedItem: Int) -> Unit) : ScrollSelectableModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {

    }

    override fun onDetach() {

    }

}
