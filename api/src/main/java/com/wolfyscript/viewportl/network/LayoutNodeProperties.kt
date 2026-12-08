package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SimpleModifierStackBuilder
import com.wolfyscript.viewportl.ui.measurement.TypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.TypedModifier
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

class LayoutNodeProperties(
    val nodeId: Long,
    val remoteModifiers: List<TypedModifier<*,*>>,
    val measurePolicy: TypedMeasurePolicy<*>,
) {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, LayoutNodeProperties> = StreamCodec.composite(
            ByteBufCodecs.LONG, LayoutNodeProperties::nodeId,
            TypedModifier.STREAM_CODEC.apply(ByteBufCodecs.list()), LayoutNodeProperties::remoteModifiers,
            TypedMeasurePolicy.STREAM_CODEC, LayoutNodeProperties::measurePolicy
        ) { nodeId, remoteModifiers, measurePolicy ->
            LayoutNodeProperties(nodeId, remoteModifiers, measurePolicy)
        }

    }

}

fun LayoutNodeProperties.createLayoutNode(view: View): LayoutNode {
    val node = LayoutNode(view, nodeId, valueSyncHolder = null)
    val modifiers = SimpleModifierStackBuilder()
    this.remoteModifiers.forEach {
        modifiers.push(it)
    }
    node.modifiers = modifiers
    node.measurePolicy = this.measurePolicy
    return node
}

fun LayoutNode.toLayoutProperty(): LayoutNodeProperties {
    return LayoutNodeProperties(id, valueSyncHolder?.remoteSyncModifiers?.toList() ?: emptyList(), measurePolicy)
}
