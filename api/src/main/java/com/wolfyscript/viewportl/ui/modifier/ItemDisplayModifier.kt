package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.ui.Attachable
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.RemoteValueProvider
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

fun ModifierStackBuilder.itemDisplay(stack: () -> ItemStack): ModifierStackBuilder {
    return push(
        ModifierTypes.itemDisplay.resolveOrThrow().createTypedModifier(ItemDisplayModifierDataImpl(SourceValueProvider(stack)))
    )
}

interface ItemDisplayModifier : ModifierData<ItemDisplayModifierNode>, SyncValueHolder<ItemDisplayModifier>, CustomPacketPayload {

    val stack: ValueProvider<ItemStack>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/item_display").toMc()
        val TYPE: CustomPacketPayload.Type<ItemDisplayModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ItemDisplayModifier> = StreamCodec.composite(
            RemoteValueProvider.STREAM_CODEC, { it.stack as RemoteValueProvider<ItemStack> },
        ) { stack ->
            ItemDisplayModifierDataImpl(stack as ValueProvider<ItemStack>)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface ItemDisplayModifierNode : ModifierNode {

    var stack: ValueProvider<ItemStack>

}

private fun itemStackSlot(provider: ValueProvider<ItemStack>): SyncSlot<ItemStack> =
    SyncSlot(provider, ItemStack.STREAM_CODEC, ItemStack::class.java)

class ItemDisplayModifierDataImpl(
    override val stack: ValueProvider<ItemStack>
) : ItemDisplayModifier {


    override fun create(layoutNode: LayoutNode): ItemDisplayModifierNode {
        return ItemDisplayModifierNodeImpl(stack)
    }

    override fun update(node: ItemDisplayModifierNode) {
        node.stack = stack
    }

    override fun linkAndCreateRemote(layoutNode: LayoutNode): ItemDisplayModifier {
        return ItemDisplayModifierDataImpl(itemStackSlot(stack).link(layoutNode))
    }

}

class ItemDisplayModifierNodeImpl(
    override var stack: ValueProvider<ItemStack>
) : ItemDisplayModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.itemDisplay

    override fun onAttach(layoutNode: LayoutNode) {
        val receiver = layoutNode.view as? ValueSyncReceiver ?: return
        (stack as? Attachable<*>)?.attach(layoutNode)
        itemStackSlot(stack).register(receiver)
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
