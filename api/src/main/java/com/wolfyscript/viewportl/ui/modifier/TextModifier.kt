package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.identifier.viewportl
import io.netty.buffer.ByteBuf
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import org.jetbrains.annotations.Range

fun ModifierStackBuilder.text(
    scale: () -> TextScale = { TextScale.Auto },
    value: () -> net.kyori.adventure.text.Component,
): ModifierStackBuilder {
    return this.textVanilla(scale) { value().vanilla() }
}

fun ModifierStackBuilder.textVanilla(scale: () -> TextScale = { TextScale.Auto }, value: () -> Component): ModifierStackBuilder {
    return push(
        ModifierTypes.text.resolveOrThrow()
            .createTypedModifier(TextModifierDataImpl(
                SyncSlot.local(TextModifier.SCALE_TYPE, SourceValueProvider(scale)),
                SyncSlot.local(TextModifier.VALUE_TYPE, SourceValueProvider(value)),
            ))
    )
}

interface TextScale {

    fun calculateScale(guiScale: Int, fontLineHeight: Int, enforceUnicode: Boolean): Float

    fun ensureUnicodeScale(enforceUnicode: Boolean, size: Int): Int = if (enforceUnicode && size % 2 != 0) {
        size + 1
    } else {
        size
    }

    companion object {

        val STREAM_CODEC: StreamCodec<ByteBuf, TextScale> = StreamCodec.of({ output, value ->
            when (value) {
                is Named -> {
                    output.writeInt(0)
                    TextSize.STREAM_CODEC.encode(output, value.size)
                }

                is Custom -> {
                    output.writeInt(1)
                    output.writeInt(value.size)
                }

                is Auto -> {
                    output.writeInt(2)
                }

                else -> throw IllegalArgumentException("Unsupported text scale type: ${value.javaClass.name}")
            }
        }, { input ->
            when (val id = input.readInt()) {
                0 -> Named(TextSize.STREAM_CODEC.decode(input))
                1 -> Custom(input.readInt())
                2 -> Auto
                else -> throw IllegalStateException("Unexpected TextScale id: $id")
            }
        })

    }

    /**
     *
     */
    class Named(val size: TextSize) : TextScale {

        override fun calculateScale(guiScale: Int, fontLineHeight: Int, enforceUnicode: Boolean): Float {
            return size.ratio / guiScale
        }

    }

    /**
     *
     */
    class Custom(val size: @Range(from = 1, to = Int.MAX_VALUE.toLong()) Int) : TextScale {

        override fun calculateScale(guiScale: Int, fontLineHeight: Int, enforceUnicode: Boolean): Float {
            return ensureUnicodeScale(enforceUnicode, size.coerceAtLeast(1)).toFloat() / guiScale
        }

    }

    /**
     * Uses the current GUI size for the text
     */
    object Auto : TextScale {

        override fun calculateScale(guiScale: Int, fontLineHeight: Int, enforceUnicode: Boolean): Float = ensureUnicodeScale(enforceUnicode, 1).toFloat()

    }

}

/**
 * Pre-defined text sizes named after their visual appearance.
 * The [ratio] is similar to the vanilla GUI scale: It defines the factor with which one font pixel is scaled up to pixels on screen.
 * A ratio of [XS] means no scaling, while a ratio of [XXXL] means one font pixel is scaled up to 7 pixel on screen.
 */
enum class TextSize(val ratio: Float) {
    XS(1f),
    SM(2f),
    Base(3f),
    LG(4f),
    XL(5f),
    XXL(6f),
    XXXL(7f);

    companion object {

        val STREAM_CODEC: StreamCodec<ByteBuf, TextSize> = ByteBufCodecs.idMapper({ TextSize.entries[it] }, { it.ordinal })

    }

}

interface TextModifier : ModifierData<TextModifierNode>, SyncedModifierData<TextModifierNode>, CustomPacketPayload {

    val scale: SyncSlot<TextScale>
    val value: SyncSlot<Component>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/text").toMc()
        val TYPE: CustomPacketPayload.Type<TextModifier> = CustomPacketPayload.Type(ID)

        internal val SCALE_TYPE = ValueType(TextScale.STREAM_CODEC, TextScale::class.java)
        internal val VALUE_TYPE = ValueType(ComponentSerialization.STREAM_CODEC, Component::class.java)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextModifier> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, { it.scale.uuid },
            UUIDUtil.STREAM_CODEC, { it.value.uuid },
        ) { scaleId, valueId ->
            TextModifierDataImpl(SyncSlot.remote(scaleId, SCALE_TYPE), SyncSlot.remote(valueId, VALUE_TYPE))
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TextModifierNode : ModifierNode {

    val view: View

    var scale: ValueProvider<TextScale>

    var value: ValueProvider<Component>

}

class TextModifierDataImpl(
    override val scale: SyncSlot<TextScale>,
    override val value: SyncSlot<Component>,
) : TextModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(scale, value)

    override fun create(layoutNode: LayoutNode): TextModifierNode {
        return TextModifierNodeImpl(layoutNode.view, scale.resolveProvider(layoutNode.view), value.resolveProvider(layoutNode.view))
    }

    override fun update(node: TextModifierNode) {
        node.value = value.resolveProvider(node.view)
        node.scale = scale.resolveProvider(node.view)
    }

}

class TextModifierNodeImpl(
    override val view: View,
    override var scale: ValueProvider<TextScale>,
    override var value: ValueProvider<Component>,
) : TextModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.text

    override fun onAttach(layoutNode: LayoutNode) {}

    override fun onDetach() {}

}

internal fun Registry<ModifierType<*, *>>.registerTextModifier() {
    register(
        ModifierTypes.text.key.key,
        createModifierType(TextModifier::class.java, TextModifierNode::class.java, TextModifier.STREAM_CODEC)
    )
}