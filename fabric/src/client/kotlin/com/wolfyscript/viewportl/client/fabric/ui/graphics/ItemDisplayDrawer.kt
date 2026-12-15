package com.wolfyscript.viewportl.client.fabric.ui.graphics

import com.wolfyscript.viewportl.client.fabric.ui.ClientDrawContext
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.DrawBounds
import com.wolfyscript.viewportl.ui.modifier.ItemDisplayModifierNode

object ItemDisplayDrawer : ClientDrawerType<ClientDrawContext, ItemDisplayModifierNode> {

    override fun draw(
        modifier: ItemDisplayModifierNode,
        context: ClientDrawContext,
        bounds: DrawBounds,
    ) {
        modifier.stack.value?.let { stack ->
            context.extractor.item(stack, context.screenX(bounds), context.screenY(bounds))
        }
    }

}