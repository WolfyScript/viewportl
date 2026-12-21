package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.scafall.wrappers.world.items.ItemStackSnapshot
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

/**
 * Adds a slot input modifier to the modifier stack that defines how an item slot behaves,
 * including placement and removal constraints and value change notification.
 *
 * The slot's value is synced to clients as a vanilla [ItemStack] (see [SyncSlot]), so the
 * client can render it and report interactions. The interaction itself is resolved and
 * applied on the server, which owns the carried (cursor) stack.
 * Clicks are resolved by the vanilla container click engine through the server-side [SlotInputMenu][com.wolfyscript.viewportl.runtime.slot.ViewportlUIMenu]
 * bridge: [canPlace]/[canTake] gate placement and removal (vanilla `mayPlace`/`mayPickup`),
 * and [onValueChange] is invoked whenever a click writes the slot's value.
 *
 * @param canPlace A predicate that determines whether the given item stack is allowed to be placed into the slot.
 * @param canTake A predicate that determines whether the given item stack is allowed to be taken from the slot.
 * @param onValueChange A callback invoked whenever the value of the slot changes, receiving the new item stack.
 * @param value A supplier that returns the current item stack displayed in the slot.
 * @return This [ModifierStackBuilder] with the [SlotInputModifierDataImpl] pushed onto the stack.
 */
fun ModifierStackBuilder.slotInput(
    canPlace: (stack: ItemStackSnapshot) -> Boolean = { _ -> true },
    canTake: (stack: ItemStackSnapshot) -> Boolean = { _ -> true },
    onValueChange: (stack: ItemStackSnapshot) -> Unit = { _ -> },
    value: () -> ItemStackSnapshot
) = push(
    ModifierTypes.slot,
    SlotInputModifierDataImpl(
        canPlace,
        canTake,
        onValueChange,
        SyncSlot.local(SlotInputModifier.STACK_TYPE, SourceValueProvider { value().unwrap() })
    )
)

internal fun Registry<ModifierType<*, *>>.registerSlotInputModifier() {
    register(
        ModifierTypes.slot.key.key,
        createModifierType(
            SlotInputModifier::class.java,
            SlotInputModifierNode::class.java,
            SlotInputModifier.STREAM_CODEC
        )
    )
}

interface SlotInputModifier : ModifierData<SlotInputModifierNode>, SyncedModifierData<SlotInputModifierNode>, CustomPacketPayload {

    val canPlace: (stack: ItemStackSnapshot) -> Boolean
    val canTake: (stack: ItemStackSnapshot) -> Boolean
    val onValueChange: (stack: ItemStackSnapshot) -> Unit
    val stack: SyncSlot<ItemStack>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/slot_input").toMc()
        val TYPE: CustomPacketPayload.Type<SlotInputModifier> = CustomPacketPayload.Type(ID)

        internal val STACK_TYPE = ValueType(ItemStack.OPTIONAL_STREAM_CODEC, ItemStack::class.java)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SlotInputModifier> = StreamCodec.composite(
            SyncSlot.codec(STACK_TYPE), SlotInputModifier::stack,
        ) { stack ->
            SlotInputModifierDataImpl(
                canPlace = { true },
                canTake = { true },
                onValueChange = { _ -> },
                stack = stack,
            )
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface SlotInputModifierNode : ModifierNode, InventoryDrawModifierNode {

    val view: View

    var canPlace: (stack: ItemStackSnapshot) -> Boolean
    var canTake: (stack: ItemStackSnapshot) -> Boolean
    var onValueChange: (stack: ItemStackSnapshot) -> Unit
    var stack: ValueProvider<ItemStack>

}

class SlotInputModifierDataImpl(
    override val canPlace: (stack: ItemStackSnapshot) -> Boolean,
    override val canTake: (stack: ItemStackSnapshot) -> Boolean,
    override val onValueChange: (stack: ItemStackSnapshot) -> Unit,
    override val stack: SyncSlot<ItemStack>,
) : SlotInputModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf<SyncSlot<*>>(stack)

    override fun create(layoutNode: LayoutNode): SlotInputModifierNode {
        return SlotInputModifierNodeImpl(
            layoutNode.view,
            canPlace,
            canTake,
            onValueChange,
            stack.resolveProvider(layoutNode.view),
        )
    }

    override fun update(node: SlotInputModifierNode) {
        node.canPlace = canPlace
        node.canTake = canTake
        node.onValueChange = onValueChange
        node.stack = stack.resolveProvider(node.view)
    }

}

class SlotInputModifierNodeImpl(
    override val view: View,
    override var canPlace: (stack: ItemStackSnapshot) -> Boolean,
    override var canTake: (stack: ItemStackSnapshot) -> Boolean,
    override var onValueChange: (stack: ItemStackSnapshot) -> Unit,
    override var stack: ValueProvider<ItemStack>,
) : SlotInputModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.slotInput

    private var previousScope: InventoryDrawScope? = null

    override fun onAttach(layoutNode: LayoutNode) {
    }

    override fun onMeasurementsChanged() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun onLayoutChanged() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun onDetach() {
        if (previousScope != null) {
            previousScope!!.clear()
        }
    }

    override fun InventoryDrawScope.draw() {
        this.drawStack(stack = (stack.value ?: ItemStack.EMPTY).snapshot())
        previousScope = this
    }

}