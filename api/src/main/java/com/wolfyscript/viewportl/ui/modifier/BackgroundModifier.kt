package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Appends a background modifier to the [ModifierStack] that fills the node's bounds with the
 * given solid [color] (ARGB), drawn behind the node's children.
 *
 * @param color the fill color as an ARGB int (alpha channel supported)
 * @return This [ModifierStackBuilder] with the background modifier appended to its stack
 */
fun ModifierStackBuilder.background(color: Int): ModifierStackBuilder {
    return background { color }
}

fun ModifierStackBuilder.background(color: () -> Int): ModifierStackBuilder {
    return push(
        ModifierTypes.background, BackgroundModifierDataImpl(
            SyncSlot.local(
                ValueTypes.INT,
                SourceValueProvider(color))
        )
    )
}

/**
 * A modifier that draws a solid-color rectangle over the node's bounds (behind its children).
 *
 * It is a [ClientDrawModifierNode] (drawerKey = [ClientDrawerKeys.background]) and is synced as a
 * wire payload carrying only its [color].
 */
interface BackgroundModifier : ModifierData<BackgroundModifierNode>, SyncedModifierData<BackgroundModifierNode>, CustomPacketPayload {

    /** The fill color as an ARGB int. */
    val color: SyncSlot<Int>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/background").toMc()
        val TYPE: CustomPacketPayload.Type<BackgroundModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, BackgroundModifier> = StreamCodec.composite(
            SyncSlot.codec(ValueTypes.INT), { it.color }
        ) { color -> BackgroundModifierDataImpl(color) }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface BackgroundModifierNode : ModifierNode, ClientDrawModifierNode {

    val view: View

    override val drawerKey: Key
        get() = ClientDrawerKeys.background

    /** The fill color as an ARGB int. */
    var color: ValueProvider<Int>

}

class BackgroundModifierDataImpl(
    override val color: SyncSlot<Int>,
) : BackgroundModifier {

    override fun create(layoutNode: LayoutNode): BackgroundModifierNode {
        return BackgroundModifierNodeImpl(color.resolveProvider(layoutNode.view))
    }

    override fun update(node: BackgroundModifierNode) {
        node.color = color.resolveProvider(node.view)
    }

    override fun syncSlots(): List<SyncSlot<*>> = listOf(color)

}

class BackgroundModifierNodeImpl(
    override var color: ValueProvider<Int>,
) : LifecycleAwareModifierNode(), BackgroundModifierNode {

    override fun onAttach() {}

    override fun onDetach() {}

}

internal fun Registry<ModifierType<*, *>>.registerBackgroundModifier() {
    register(
        ModifierTypes.background.key.key,
        createModifierType(
            BackgroundModifier::class.java,
            BackgroundModifierNode::class.java,
            BackgroundModifier.STREAM_CODEC
        )
    )
}