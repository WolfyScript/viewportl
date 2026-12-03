package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

fun ModifierStackBuilder.itemDisplay(stack: ItemStack): ModifierStackBuilder {
    return push(
        ModifierTypes.itemDisplay.resolveOrThrow().createTypedModifier(ItemDisplayModifierDataImpl(stack))
    )
}

interface ItemDisplayModifier : ModifierData<ItemDisplayModifierNode>, CustomPacketPayload {

    val stack: ItemStack

    companion object {

        val ID: Identifier = Key.viewportl("modifier/item_display").toMc()
        val TYPE: CustomPacketPayload.Type<ItemDisplayModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ItemDisplayModifier> = StreamCodec.composite(
            ItemStack.STREAM_CODEC, { it.stack },
        ) { stack ->
            ItemDisplayModifierDataImpl(stack)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface ItemDisplayModifierNode : ModifierNode {

    var stack: ItemStack

}

class ItemDisplayModifierDataImpl(
    override val stack: ItemStack
) : ItemDisplayModifier {


    override fun create(layoutNode: LayoutNode): ItemDisplayModifierNode {
        return ItemDisplayModifierNodeImpl(stack)
    }

    override fun update(node: ItemDisplayModifierNode) {
        node.stack = stack
    }

}

class ItemDisplayModifierNodeImpl(
    override var stack: ItemStack
) : ItemDisplayModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {

    }

    override fun onDetach() {

    }

}

internal fun Registry<ModifierType<*, *>>.registerItemDisplayModifier() {
    register(
        ModifierTypes.itemDisplay.key.key,
        createModifierType(ItemDisplayModifier::class.java, ItemDisplayModifierNode::class.java, ItemDisplayModifier.STREAM_CODEC)
    )
}
