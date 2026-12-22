package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode

object SlotInputDrawer : ClientDrawerType<ClientDrawContext, SlotInputModifierNode> {

    override fun draw(
        modifier: SlotInputModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        // Use the vanilla slot widget rendering instead of rendering something custom here
        // The drawer is currently required to get the draw bounds
    }

}