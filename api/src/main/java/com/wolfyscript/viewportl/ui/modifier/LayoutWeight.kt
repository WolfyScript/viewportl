package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

class LayoutWeightModifier(
    val weight: Float,
    val fill: Boolean,
) : ModifierData<LayoutWeightNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/layout_weight").toMc()
        val TYPE: CustomPacketPayload.Type<LayoutWeightModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, LayoutWeightModifier> = StreamCodec.composite(
            ByteBufCodecs.FLOAT, LayoutWeightModifier::weight,
            ByteBufCodecs.BOOL, LayoutWeightModifier::fill,
        ) { weight, fill ->
            LayoutWeightModifier(weight, fill)
        }
    }

    override fun create(layoutNode: LayoutNode): LayoutWeightNode {
        return LayoutWeightNode(weight, fill)
    }

    override fun update(node: LayoutWeightNode) {
        node.weight = weight
        node.fill = fill
    }

    override fun type(): CustomPacketPayload.Type<LayoutWeightModifier> = TYPE

}

class LayoutWeightNode(
    var weight: Float,
    var fill: Boolean,
) : ModifierNode, ScopeDataModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

    override fun modifyScopeData(data: Any?): RowColumnScopeData =
        (data as? RowColumnScopeData ?: RowColumnScopeData()).also {
            it.weight = weight
            it.fill = fill
        }

}

internal fun Registry<ModifierType<*, *>>.registerLayoutWeightModifier() {
    register(
        ModifierTypes.layoutWeight.key.key,
        createModifierType(
            LayoutWeightModifier::class.java,
            LayoutWeightNode::class.java,
            LayoutWeightModifier.STREAM_CODEC
        )
    )
}