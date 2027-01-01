package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.layout.*
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

fun ModifierStackBuilder.width(width: Dp) = pushSizeModifier(SizeModifier(minWidth = width, maxWidth = width))

fun ModifierStackBuilder.height(height: Dp) = pushSizeModifier(SizeModifier(minHeight = height, maxHeight = height))

fun ModifierStackBuilder.size(size: Dp) = pushSizeModifier(
    SizeModifier(minWidth = size, minHeight = size, maxWidth = size, maxHeight = size)
)

fun ModifierStackBuilder.size(width: Dp, height: Dp) = pushSizeModifier(
    SizeModifier(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height)
)

fun ModifierStackBuilder.widthIn(min: Dp, max: Dp) = pushSizeModifier(SizeModifier(minWidth = min, maxWidth = max))

fun ModifierStackBuilder.heightIn(min: Dp, max: Dp) = pushSizeModifier(SizeModifier(minHeight = min, maxHeight = max))

fun ModifierStackBuilder.sizeIn(minWidth: Dp, minHeight: Dp, maxWidth: Dp, maxHeight: Dp) = pushSizeModifier(
    SizeModifier(minWidth = minWidth, minHeight = minHeight, maxWidth = maxWidth, maxHeight = maxHeight)
)

fun ModifierStackBuilder.requireWidth(width: Dp) = pushSizeModifier(
    SizeModifier(minWidth = width, maxWidth = width, enforceIncoming = false)
)

fun ModifierStackBuilder.requireHeight(height: Dp) = pushSizeModifier(
    SizeModifier(minHeight = height, maxHeight = height, enforceIncoming = false)
)

fun ModifierStackBuilder.requireSize(size: Dp) = pushSizeModifier(
    SizeModifier(minWidth = size, minHeight = size, maxWidth = size, maxHeight = size, enforceIncoming = false)
)

fun ModifierStackBuilder.requireSize(width: Dp, height: Dp) = pushSizeModifier(
    SizeModifier(
        minWidth = width, maxWidth = width, minHeight = height, maxHeight = height,
        enforceIncoming = false
    )
)

fun ModifierStackBuilder.requireWidthIn(min: Dp, max: Dp) = pushSizeModifier(
    SizeModifier(
        minWidth = min,
        maxWidth = max,
        enforceIncoming = false
    )
)

fun ModifierStackBuilder.requireHeightIn(min: Dp, max: Dp) = pushSizeModifier(
    SizeModifier(minHeight = min, maxHeight = max, enforceIncoming = false)
)

fun ModifierStackBuilder.requireSizeIn(
    minWidth: Dp,
    minHeight: Dp,
    maxWidth: Dp,
    maxHeight: Dp,
) = pushSizeModifier(
    SizeModifier(
        minWidth = minWidth, minHeight = minHeight, maxWidth = maxWidth, maxHeight = maxHeight,
        enforceIncoming = false
    )
)

private fun ModifierStackBuilder.pushSizeModifier(modifier: SizeModifier): ModifierStackBuilder =
    push(ModifierTypes.size, modifier)

/**
 * Specifies a minimum [width][minWidth] or [height][minHeight],
 * that applies when the incoming [minWidth][com.wolfyscript.viewportl.ui.layout.Constraints.minWidth]/[minHeight][com.wolfyscript.viewportl.ui.layout.Constraints.minHeight] is `0`.
 */
fun ModifierStackBuilder.defaultMinSize(minWidth: Dp = Dp.Unspecified, minHeight: Dp = Dp.Unspecified) = push(
    ModifierTypes.defaultMinSize,
    DefaultMinSizeModifier(minWidth, minHeight)
)

fun ModifierStackBuilder.fillMaxWidth(fraction: Float = 1f) = push(
    ModifierTypes.fill,
    FillModifierData(FillDirection.Horizontal, fraction)
)

fun ModifierStackBuilder.fillMaxHeight(fraction: Float = 1f) = push(
    ModifierTypes.fill,
    FillModifierData(FillDirection.Vertical, fraction)
)

fun ModifierStackBuilder.fillMaxSize(fraction: Float = 1f) = push(
    ModifierTypes.fill,
    FillModifierData(FillDirection.Both, fraction)
)

class SizeModifier(
    val minWidth: Dp = Dp.Unspecified,
    val minHeight: Dp = Dp.Unspecified,
    val maxWidth: Dp = Dp.Unspecified,
    val maxHeight: Dp = Dp.Unspecified,
    val enforceIncoming: Boolean = true,
) : ModifierData<SizeModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/size").toMc()
        val TYPE: CustomPacketPayload.Type<SizeModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SizeModifier> = StreamCodec.composite(
            Dp.STREAM_CODEC, SizeModifier::minWidth,
            Dp.STREAM_CODEC, SizeModifier::minHeight,
            Dp.STREAM_CODEC, SizeModifier::maxWidth,
            Dp.STREAM_CODEC, SizeModifier::maxHeight,
            ByteBufCodecs.BOOL, SizeModifier::enforceIncoming
        ) { minWidth, minHeight, maxWidth, maxHeight, enforceIncoming ->
            SizeModifier(minWidth, minHeight, maxWidth, maxHeight, enforceIncoming)
        }
    }

    override fun create(layoutNode: LayoutNode): SizeModifierNode {
        return SizeModifierNode(
            minWidth, minHeight, maxWidth, maxHeight, enforceIncoming
        )
    }

    override fun update(node: SizeModifierNode) {

    }

    override fun type(): CustomPacketPayload.Type<SizeModifier> = TYPE

}

class SizeModifierNode(
    val minWidth: Dp = Dp.Unspecified,
    val minHeight: Dp = Dp.Unspecified,
    val maxWidth: Dp = Dp.Unspecified,
    val maxHeight: Dp = Dp.Unspecified,
    val enforceIncoming: Boolean,
) : LifecycleAwareModifierNode(), LayoutModifierNode, ModifierNode {

    private fun targetConstraints(outerMaxWidth: Dp, outerMaxHeight: Dp): Constraints {
        val maxWidth: Dp = if (maxWidth.isSpecified) {
            maxWidth.value.coerceAtLeast(0f).dp
        } else {
            outerMaxWidth
        }

        val maxHeight: Dp = if (maxHeight.isSpecified) {
            maxHeight.value.coerceAtLeast(0f).dp
        } else {
            outerMaxHeight
        }

        val minWidth: Dp = if (minWidth.isSpecified) {
            minWidth.value.coerceIn(0f, maxWidth.value).dp
        } else {
            Dp.Zero
        }

        val minHeight: Dp = if (minHeight.isSpecified) {
            minHeight.value.coerceIn(0f, maxHeight.value).dp
        } else {
            Dp.Zero
        }

        return Constraints(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            minWidth = minWidth,
            minHeight = minHeight,
        )
    }

    override fun onAttach() {

    }

    override fun onDetach() {

    }

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        val target = targetConstraints(constraints.maxWidth, constraints.maxHeight)
        val modifiedConstraints: Constraints = if (enforceIncoming) {
            constraints.constrain(target)
        } else {
            val resolvedMinWidth = if (minWidth.isSpecified) {
                target.minWidth
            } else {
                constraints.minWidth
            }
            val resolvedMaxWidth = if (maxWidth.isSpecified) {
                target.maxWidth
            } else {
                constraints.maxWidth
            }
            val resolvedMinHeight = if (minHeight.isSpecified) {
                target.minHeight
            } else {
                constraints.minHeight
            }
            val resolvedMaxHeight = if (maxHeight.isSpecified) {
                target.maxHeight
            } else {
                constraints.maxHeight
            }

            Constraints(
                resolvedMinWidth,
                resolvedMaxWidth,
                resolvedMinHeight,
                resolvedMaxHeight
            )
        }
        return modifyLayout(modifiedConstraints) { it }
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicWidth(height: Dp): Dp {
        return if (minWidth.isSpecified && maxWidth.isSpecified && minWidth.value == maxWidth.value) {
            maxWidth
        } else {
            childIntrinsicMinWidth(height)
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicWidth(height: Dp): Dp {
        return if (minWidth.isSpecified && maxWidth.isSpecified && minWidth.value == maxWidth.value) {
            maxWidth
        } else {
            childIntrinsicMaxWidth(height)
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMinIntrinsicHeight(width: Dp): Dp {
        return if (minHeight.isSpecified && maxHeight.isSpecified && minHeight.value == maxHeight.value) {
            maxHeight
        } else {
            childIntrinsicMinHeight(width)
        }
    }

    override fun IntrinsicModifyIncomingScope.modifyMaxIntrinsicHeight(width: Dp): Dp {
        return if (minHeight.isSpecified && maxHeight.isSpecified && minHeight.value == maxHeight.value) {
            maxHeight
        } else {
            childIntrinsicMaxHeight(width)
        }
    }

}

class DefaultMinSizeModifier(
    val minWidth: Dp = Dp.Unspecified,
    val minHeight: Dp = Dp.Unspecified,
) : ModifierData<DefaultMinSizeModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/default_min_size").toMc()
        val TYPE: CustomPacketPayload.Type<DefaultMinSizeModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, DefaultMinSizeModifier> = StreamCodec.composite(
            Dp.STREAM_CODEC, DefaultMinSizeModifier::minWidth,
            Dp.STREAM_CODEC, DefaultMinSizeModifier::minHeight,
        ) { minWidth, minHeight ->
            DefaultMinSizeModifier(minWidth, minHeight)
        }
    }

    override fun create(layoutNode: LayoutNode): DefaultMinSizeModifierNode {
        return DefaultMinSizeModifierNode(minWidth, minHeight)
    }

    override fun update(node: DefaultMinSizeModifierNode) {
        node.minWidth = minWidth
        node.minHeight = minHeight
    }

    override fun type(): CustomPacketPayload.Type<DefaultMinSizeModifier> = TYPE

}

class DefaultMinSizeModifierNode(
    var minWidth: Dp = Dp.Unspecified,
    var minHeight: Dp = Dp.Unspecified,
) : LifecycleAwareModifierNode(), LayoutModifierNode {

    override fun onAttach() {}

    override fun onDetach() {}

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        val modifiedConstraints = Constraints(
            minWidth = if (minWidth.isSpecified) {
                if (constraints.minWidth.value == 0f) {
                    minWidth.value.coerceIn(0f, constraints.maxWidth.value).dp
                } else {
                    constraints.minWidth
                }
            } else {
                constraints.minWidth
            },
            maxWidth = constraints.maxWidth,
            minHeight = if (minHeight.isSpecified) {
                Dp(
                    if (constraints.minHeight.value == 0f) {
                        minHeight.value.coerceIn(0f, constraints.maxHeight.value)
                    } else {
                        constraints.minHeight.value
                    }
                )
            } else {
                constraints.minHeight
            },
            maxHeight = constraints.maxHeight,
        )
        return modifyLayout(modifiedConstraints) { it }
    }

}

class FillModifierData(
    val direction: FillDirection,
    val fraction: Float,
) : ModifierData<FillModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/fill").toMc()
        val TYPE: CustomPacketPayload.Type<FillModifierData> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, FillModifierData> = StreamCodec.composite(
            FillDirection.STREAM_CODEC, FillModifierData::direction,
            ByteBufCodecs.FLOAT, FillModifierData::fraction,
        ) { direction, fraction ->
            FillModifierData(direction, fraction)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    override fun create(layoutNode: LayoutNode): FillModifierNode {
        return FillModifierNode(direction, fraction)
    }

    override fun update(node: FillModifierNode) {
        node.direction = direction
        node.fraction = fraction
    }

}

class FillModifierNode(
    var direction: FillDirection,
    var fraction: Float,
) : LifecycleAwareModifierNode(), LayoutModifierNode {

    override fun LayoutModifyScope.modify(constraints: Constraints): LayoutModification {
        val correctFraction = fraction.coerceIn(0f, 1f)

        val minWidth = if (direction.isHorizontal) {
            (constraints.maxWidth * correctFraction).coerceIn(constraints.minWidth, constraints.maxWidth)
        } else {
            constraints.minWidth
        }

        val minHeight = if (direction.isVertical) {
            (constraints.maxHeight * correctFraction).coerceIn(constraints.minHeight, constraints.maxHeight)
        } else {
            constraints.minHeight
        }

        return modifyLayout(
            modifiedConstraints = Constraints(
                minWidth,
                constraints.maxWidth,
                minHeight,
                constraints.maxHeight
            )
        ) {
            modifyMeasure(it.measuredWidth, it.measuredHeight, Offset.Zero)
        }
    }

    override fun onAttach() {

    }

    override fun onDetach() {

    }

}

internal fun Registry<ModifierType<*, *>>.registerSizeModifier() {
    register(
        ModifierTypes.size.key.key,
        createModifierType(
            SizeModifier::class.java,
            SizeModifierNode::class.java,
            SizeModifier.STREAM_CODEC
        )
    )
}

internal fun Registry<ModifierType<*, *>>.registerDefaultMinSizeModifier() {
    register(
        ModifierTypes.defaultMinSize.key.key, createModifierType(
            DefaultMinSizeModifier::class.java,
            DefaultMinSizeModifierNode::class.java,
            DefaultMinSizeModifier.STREAM_CODEC
        )
    )
}

internal fun Registry<ModifierType<*, *>>.registerFillModifier() {
    register(
        ModifierTypes.fill.key.key, createModifierType(
            FillModifierData::class.java,
            FillModifierNode::class.java,
            FillModifierData.STREAM_CODEC
        )
    )
}
