package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.viewportl
import io.netty.buffer.ByteBuf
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
            .createTypedModifier(TextModifierDataImpl(SourceValueProvider(scale), SourceValueProvider(value)))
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

interface TextModifier : ModifierData<TextModifierNode>, SyncValueHolder<TextModifier>, CustomPacketPayload {

    val scale: ValueProvider<TextScale>
    val value: ValueProvider<Component>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/text").toMc()
        val TYPE: CustomPacketPayload.Type<TextModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextModifier> = StreamCodec.composite(
            RemoteValueProvider.STREAM_CODEC, { it.scale as RemoteValueProvider<*> },
            RemoteValueProvider.STREAM_CODEC, { it.value as RemoteValueProvider<*> },
        ) { size, value ->
            TextModifierDataImpl(size as ValueProvider<TextScale>, value as ValueProvider<Component>)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TextModifierNode : ModifierNode {

    var scale: ValueProvider<TextScale>

    var value: ValueProvider<Component>

}

class TextModifierDataImpl(
    override val scale: ValueProvider<TextScale>,
    override val value: ValueProvider<Component>,
) : TextModifier {

    override fun create(layoutNode: LayoutNode): TextModifierNode {
        return TextModifierNodeImpl(scale, value)
    }

    override fun update(node: TextModifierNode) {
        node.value = value
        node.scale = scale
    }

    override fun linkAndCreateRemote(layoutNode: LayoutNode): TextModifier {
        return TextModifierDataImpl(
            textScaleSlot(scale).link(layoutNode),
            textValueSlot(value).link(layoutNode),
        )
    }

}

private fun textScaleSlot(provider: ValueProvider<TextScale>): SyncSlot<TextScale> =
    SyncSlot(provider, TextScale.STREAM_CODEC, TextScale::class.java)

private fun textValueSlot(provider: ValueProvider<Component>): SyncSlot<Component> =
    SyncSlot(provider, ComponentSerialization.STREAM_CODEC, Component::class.java)

class TextModifierNodeImpl(
    override var scale: ValueProvider<TextScale>,
    override var value: ValueProvider<Component>,
) : TextModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key = ClientDrawerKeys.text

    override fun onAttach(layoutNode: LayoutNode) {
        val receiver = layoutNode.view as? ValueSyncReceiver ?: return
        (scale as? Attachable<*>)?.attach(layoutNode)
        (value as? Attachable<*>)?.attach(layoutNode)
        textScaleSlot(scale).register(receiver)
        textValueSlot(value).register(receiver)
    }

    override fun onDetach() {

    }

}

internal fun Registry<ModifierType<*, *>>.registerTextModifier() {
    register(
        ModifierTypes.text.key.key,
        createModifierType(TextModifier::class.java, TextModifierNode::class.java, TextModifier.STREAM_CODEC)
    )
}
