package com.wolfyscript.viewportl.foundation.layout

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.IntrinsicSize
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.layout.constrain
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

fun ModifierStackBuilder.width(intrinsicSize: IntrinsicSize) =
    push(ModifierTypes.intrinsicWidth, IntrinsicWidthModifier(intrinsicSize, true))

fun ModifierStackBuilder.height(intrinsicSize: IntrinsicSize) =
    push(ModifierTypes.intrinsicHeight, IntrinsicHeightModifier(intrinsicSize, true))

fun ModifierStackBuilder.requiredWidth(intrinsicSize: IntrinsicSize) =
    push(ModifierTypes.intrinsicWidth, IntrinsicWidthModifier(intrinsicSize, false))

fun ModifierStackBuilder.requiredHeight(intrinsicSize: IntrinsicSize) =
    push(ModifierTypes.intrinsicHeight, IntrinsicHeightModifier(intrinsicSize, false))

internal fun Registry<ModifierType<*, *>>.registerIntrinsicModifiers() {
    register(
        ModifierTypes.intrinsicWidth.key.key,
        createModifierType(
            IntrinsicWidthModifier::class.java,
            IntrinsicsWidthModifierNode::class.java,
            IntrinsicWidthModifier.STREAM_CODEC
        )
    )
    register(
        ModifierTypes.intrinsicHeight.key.key,
        createModifierType(
            IntrinsicHeightModifier::class.java,
            IntrinsicsHeightModifierNode::class.java,
            IntrinsicHeightModifier.STREAM_CODEC
        )
    )
}

class IntrinsicWidthModifier(
    val width: IntrinsicSize,
    val enforceIncoming: Boolean,
) : ModifierData<IntrinsicsWidthModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/intrinsic_width").toMc()
        val TYPE: CustomPacketPayload.Type<IntrinsicWidthModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, IntrinsicWidthModifier> = StreamCodec.composite(
            IntrinsicSize.STREAM_CODEC, IntrinsicWidthModifier::width,
            ByteBufCodecs.BOOL, IntrinsicWidthModifier::enforceIncoming,
        ) { width, enforceIncoming ->
            IntrinsicWidthModifier(width, enforceIncoming)
        }
    }

    override fun create(layoutNode: LayoutNode): IntrinsicsWidthModifierNode = IntrinsicsWidthModifierNode(width, enforceIncoming)

    override fun update(node: IntrinsicsWidthModifierNode) {
        node.width = this.width
        node.enforceIncoming = this.enforceIncoming
    }

    override fun type(): CustomPacketPayload.Type<IntrinsicWidthModifier> = TYPE

}

class IntrinsicsWidthModifierNode(
    var width: IntrinsicSize,
    var enforceIncoming: Boolean,
) : LayoutModifierNode, ModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        val intrinsicWidth = if (width == IntrinsicSize.Min) {
            minIntrinsicWidth(constraints.maxHeight)
        } else {
            maxIntrinsicWidth(constraints.maxHeight)
        }.coerceAtLeast(Dp.Zero)

        val intrinsicConstraints = Constraints(minWidth = intrinsicWidth, maxWidth = intrinsicWidth)

        return modifyLayout(
            if (enforceIncoming) {
                constraints.constrain(intrinsicConstraints)
            } else {
                intrinsicConstraints
            }
        ) {
            modifyMeasure(it.measuredWidth, it.measuredHeight, Offset.Zero)
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicWidth(height: Dp): Dp =
        if (width == IntrinsicSize.Min) {
            childIntrinsicMinWidth(height)
        } else {
            childIntrinsicMaxWidth(height)
        }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicWidth(height: Dp): Dp =
        if (width == IntrinsicSize.Min) {
            childIntrinsicMinWidth(height)
        } else {
            childIntrinsicMaxWidth(height)
        }

}

class IntrinsicHeightModifier(
    val height: IntrinsicSize,
    val enforceIncoming: Boolean,
) : ModifierData<IntrinsicsHeightModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/intrinsic_height").toMc()
        val TYPE: CustomPacketPayload.Type<IntrinsicHeightModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, IntrinsicHeightModifier> = StreamCodec.composite(
            IntrinsicSize.STREAM_CODEC, IntrinsicHeightModifier::height,
            ByteBufCodecs.BOOL, IntrinsicHeightModifier::enforceIncoming,
        ) { width, enforceIncoming ->
            IntrinsicHeightModifier(width, enforceIncoming)
        }
    }

    override fun create(layoutNode: LayoutNode): IntrinsicsHeightModifierNode = IntrinsicsHeightModifierNode(height, enforceIncoming)

    override fun update(node: IntrinsicsHeightModifierNode) {
        node.height = this.height
        node.enforceIncoming = this.enforceIncoming
    }

    override fun type(): CustomPacketPayload.Type<IntrinsicHeightModifier> = TYPE

}

class IntrinsicsHeightModifierNode(
    var height: IntrinsicSize,
    var enforceIncoming: Boolean,
) : LayoutModifierNode, ModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        val intrinsicHeight = if (height == IntrinsicSize.Min) {
            minIntrinsicHeight(constraints.maxWidth)
        } else {
            maxIntrinsicHeight(constraints.maxWidth)
        }.coerceAtLeast(Dp.Zero)

        val intrinsicConstraints = Constraints(minHeight = intrinsicHeight, maxHeight = intrinsicHeight)

        return modifyLayout(
            if (enforceIncoming) {
                constraints.constrain(intrinsicConstraints)
            } else {
                intrinsicConstraints
            }
        ) {
            modifyMeasure(it.measuredWidth, it.measuredHeight, Offset.Zero)
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicHeight(width: Dp): Dp =
        if (this@IntrinsicsHeightModifierNode.height == IntrinsicSize.Min) {
            childIntrinsicMinHeight(width)
        } else {
            childIntrinsicMaxHeight(width)
        }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicHeight(width: Dp): Dp =
        if (this@IntrinsicsHeightModifierNode.height == IntrinsicSize.Min) {
            childIntrinsicMinHeight(width)
        } else {
            childIntrinsicMaxHeight(width)
        }

}
