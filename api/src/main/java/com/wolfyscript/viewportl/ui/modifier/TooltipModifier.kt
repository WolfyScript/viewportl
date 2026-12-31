package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Appends a tooltip modifier to the [ModifierStack] that shows the synced [value] as a tooltip
 * while the node is hovered.
 *
 * The tooltip content is a synced value (server-authoritative), like [TextModifier]'s text. The
 * client drawer only extracts the tooltip on hover (see the fabric `TooltipDrawer`); it never draws
 * anything itself.
 *
 * Prefer the [Tooltip][com.wolfyscript.viewportl.foundation.Tooltip] composable, which remembers
 * the slot so its sync uuid stays stable across recompositions.
 *
 * @param value the synced tooltip content slot
 * @return This [ModifierStackBuilder] with the tooltip modifier appended to its stack
 */
fun ModifierStackBuilder.tooltip(value: SyncSlot<Component>): ModifierStackBuilder {
    return push(ModifierTypes.tooltip.resolveOrThrow().createTypedModifier(TooltipModifierDataImpl(value)))
}

/**
 * A modifier that shows a tooltip while its node is hovered, replacing the Minecraft `Tooltip`/
 * `WidgetTooltipHolder` widgets.
 *
 * It is a [ClientDrawModifierNode] (drawerKey = [ClientDrawerKeys.tooltip]) whose drawer only
 * extracts tooltip content on hover (the client's second tooltip pass, first-call-wins). The
 * content is a synced [Component] ([VALUE_TYPE]), so all viewers see the same tooltip.
 */
interface TooltipModifier : ModifierData<TooltipModifierNode>, SyncedModifierData<TooltipModifierNode>, CustomPacketPayload {

    val value: SyncSlot<Component>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/tooltip").toMc()
        val TYPE: CustomPacketPayload.Type<TooltipModifier> = CustomPacketPayload.Type(ID)

        internal val VALUE_TYPE = ValueType(ComponentSerialization.STREAM_CODEC, Component::class.java)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TooltipModifier> = StreamCodec.composite(
            SyncSlot.codec(VALUE_TYPE), { it.value },
        ) { value ->
            TooltipModifierDataImpl(value)
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TooltipModifierNode : ModifierNode {

    val view: View

    var value: ValueProvider<Component>

}

class TooltipModifierDataImpl(
    override val value: SyncSlot<Component>,
) : TooltipModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(value)

    override fun create(layoutNode: LayoutNode): TooltipModifierNode {
        return TooltipModifierNodeImpl(layoutNode.view, value.resolveProvider(layoutNode.view))
    }

    override fun update(node: TooltipModifierNode) {
        node.value = value.resolveProvider(node.view)
    }

}

class TooltipModifierNodeImpl(
    override val view: View,
    override var value: ValueProvider<Component>,
) : TooltipModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.tooltip

    override fun onAttach() {}

    override fun onDetach() {}

}

internal fun Registry<ModifierType<*, *>>.registerTooltipModifier() {
    register(
        ModifierTypes.tooltip.key.key,
        createModifierType(TooltipModifier::class.java, TooltipModifierNode::class.java, TooltipModifier.STREAM_CODEC)
    )
}