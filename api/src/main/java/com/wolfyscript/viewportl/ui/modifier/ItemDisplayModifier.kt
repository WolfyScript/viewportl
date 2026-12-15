package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

fun ModifierStackBuilder.itemDisplay(stack: () -> ItemStack): ModifierStackBuilder {
    return push(
        ModifierTypes.itemDisplay.resolveOrThrow().createTypedModifier(ItemDisplayModifierDataImpl(
            SyncSlot.local(ItemDisplayModifier.STACK_TYPE, SourceValueProvider(stack))
        ))
    )
}

interface ItemDisplayModifier : ModifierData<ItemDisplayModifierNode>, SyncedModifierData<ItemDisplayModifierNode>, CustomPacketPayload {

    val stack: SyncSlot<ItemStack>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/item_display").toMc()
        val TYPE: CustomPacketPayload.Type<ItemDisplayModifier> = CustomPacketPayload.Type(ID)

        internal val STACK_TYPE = ValueType(ItemStack.STREAM_CODEC, ItemStack::class.java)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ItemDisplayModifier> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, { it.stack.uuid },
        ) { stackId ->
            ItemDisplayModifierDataImpl(SyncSlot.remote(stackId, STACK_TYPE))
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface ItemDisplayModifierNode : ModifierNode {

    val view: View

    var stack: ValueProvider<ItemStack>

}

class ItemDisplayModifierDataImpl(
    override val stack: SyncSlot<ItemStack>
) : ItemDisplayModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf<SyncSlot<*>>(stack)

    override fun create(layoutNode: LayoutNode): ItemDisplayModifierNode {
        return ItemDisplayModifierNodeImpl(layoutNode.view, stack.resolveProvider(layoutNode.view))
    }

    override fun update(node: ItemDisplayModifierNode) {
        node.stack = stack.resolveProvider(node.view)
    }

}

class ItemDisplayModifierNodeImpl(
    override val view: View,
    override var stack: ValueProvider<ItemStack>
) : ItemDisplayModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.itemDisplay

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

}

internal fun Registry<ModifierType<*, *>>.registerItemDisplayModifier() {
    register(
        ModifierTypes.itemDisplay.key.key,
        createModifierType(ItemDisplayModifier::class.java, ItemDisplayModifierNode::class.java, ItemDisplayModifier.STREAM_CODEC)
    )
}