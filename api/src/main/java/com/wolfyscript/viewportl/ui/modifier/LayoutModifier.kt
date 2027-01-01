package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.layout.Constraints

/**
 * Pushes a layout modifier onto this [ModifierStackBuilder] that will modify the incoming
 * [Constraints] and produce a [LayoutModification] during the layout pass.
 *
 * The [modifyFn] is invoked within a [LayoutModifyScope] where intrinsic dimension helpers
 * are available. The modifications are applied top-down, so the node receives the
 * [LayoutModification] after the last modifier in the stack.
 *
 * > **Note: This modifier only works on the side (Client/Server) that measures and applies the layout.**
 * > - **Custom UIs are laid out and rendered on the Client-side.**
 * > - **Inventory UIs are laid out and rendered on the Server-side.**
 * >
 * > **This modifier is ignored when used on the wrong side.**
 *
 * @param modifyFn a function executed within a [LayoutModifyScope] that receives the
 * incoming [Constraints] and returns a [LayoutModification] describing how the
 * constraints and measure should be modified.
 * @return this [ModifierStackBuilder] with the [LayoutModifierData] wrapping [modifyFn]
 * pushed onto the internal modifier stack.
 */
fun ModifierStackBuilder.modifyLayout(modifyFn: LayoutModifyScope.(Constraints) -> LayoutModification): ModifierStackBuilder =
    push(ModifierTypes.layout, LayoutModifierData(modifyFn))


internal fun Registry<ModifierType<*, *>>.registerLayoutModifier() {
    register(
        ModifierTypes.layout.key.key,
        createModifierType(LayoutModifierData::class.java, LayoutModifierNode::class.java)
    )
}

class LayoutModifierData(
    val layoutFn: LayoutModifyScope.(Constraints) -> LayoutModification,
) : ModifierData<LayoutModifierNode> {

    override fun create(layoutNode: LayoutNode): LayoutModifierNode {
        return CustomLayoutModifierNode(layoutFn)
    }

    override fun update(node: LayoutModifierNode) {

    }

}

class CustomLayoutModifierNode(val layoutFn: LayoutModifyScope.(Constraints) -> LayoutModification) :
    LifecycleAwareModifierNode(), LayoutModifierNode {

    override fun LayoutModifyScope.modify(
        constraints: Constraints,
    ): LayoutModification {
        return layoutFn(constraints)
    }

    override fun onAttach() {

    }

    override fun onDetach() {

    }

}
