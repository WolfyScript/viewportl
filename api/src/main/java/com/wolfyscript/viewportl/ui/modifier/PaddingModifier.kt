package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.layout.*
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

fun ModifierStackBuilder.padding(
    start: Dp = Dp.Zero,
    top: Dp = Dp.Zero,
    end: Dp = Dp.Zero,
    bottom: Dp = Dp.Zero,
) = push(ModifierTypes.padding, PaddingModifier(start, top, end, bottom))

fun ModifierStackBuilder.padding(
    horizontal: Dp = Dp.Zero,
    vertical: Dp = Dp.Zero,
) = push(
    ModifierTypes.padding,
    PaddingModifier(
        horizontal,
        vertical,
        horizontal,
        vertical
    )
)

fun ModifierStackBuilder.padding(
    all: Dp = Dp.Zero,
) = push(ModifierTypes.padding, PaddingModifier(all, all, all, all))


class PaddingModifier(
    val start: Dp = Dp.Zero,
    val top: Dp = Dp.Zero,
    val end: Dp = Dp.Zero,
    val bottom: Dp = Dp.Zero,
) : ModifierData<PaddingModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/padding").toMc()
        val TYPE: CustomPacketPayload.Type<PaddingModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, PaddingModifier> = StreamCodec.composite(
            Dp.STREAM_CODEC, PaddingModifier::start,
            Dp.STREAM_CODEC, PaddingModifier::top,
            Dp.STREAM_CODEC, PaddingModifier::end,
            Dp.STREAM_CODEC, PaddingModifier::bottom
        ) { start, top, end, bottom ->
            PaddingModifier(start, top, end, bottom)
        }
    }

    override fun create(layoutNode: LayoutNode): PaddingModifierNode {
        return PaddingModifierNode(start, top, end, bottom)
    }

    override fun update(node: PaddingModifierNode) {
        node.start = start
        node.top = top
        node.end = end
        node.bottom = bottom
    }

    override fun type(): CustomPacketPayload.Type<PaddingModifier> = TYPE

}

class PaddingModifierNode(
    internal var start: Dp = Dp.Zero,
    internal var top: Dp = Dp.Zero,
    internal var end: Dp = Dp.Zero,
    internal var bottom: Dp = Dp.Zero,
) : LifecycleAwareModifierNode(), LayoutModifierNode {

    override fun LayoutModifyScope.modify(
        constraints: Constraints,
    ): LayoutModification {
        val horizontal = start + end
        val vertical = top + bottom
        val modifiedConstraints = constraints.offset(-horizontal, -vertical)

        return modifyLayout(modifiedConstraints) { childMeasure ->
            val width = constraints.constrainWidth(childMeasure.measuredWidth + horizontal)
            val height = constraints.constrainHeight(childMeasure.measuredHeight + vertical)
            modifyMeasure(width, height, Offset(start, top))
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicWidth(height: Dp): Dp {
        val horizontal = start + end
        val vertical = top + bottom
        return childIntrinsicMinWidth((height - vertical).coerceAtLeast(Dp.Zero)) + horizontal
    }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicWidth(height: Dp): Dp {
        val horizontal = start + end
        val vertical = top + bottom
        return childIntrinsicMaxWidth((height - vertical).coerceAtLeast(Dp.Zero)) + horizontal
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicHeight(width: Dp): Dp {
        val horizontal = start + end
        val vertical = top + bottom
        return childIntrinsicMinHeight((width - horizontal).coerceAtLeast(Dp.Zero)) + vertical
    }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicHeight(width: Dp): Dp {
        val horizontal = start + end
        val vertical = top + bottom
        return childIntrinsicMaxHeight((width - horizontal).coerceAtLeast(Dp.Zero)) + vertical
    }

    override fun onAttach() {

    }

    override fun onDetach() {

    }

}

internal fun Registry<ModifierType<*,*>>.registerPaddingModifier() {
    register(ModifierTypes.padding.key.key, createModifierType(PaddingModifier::class.java, PaddingModifierNode::class.java, PaddingModifier.STREAM_CODEC))
}
