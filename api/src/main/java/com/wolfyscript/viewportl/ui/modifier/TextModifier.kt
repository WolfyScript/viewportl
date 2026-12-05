package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.network.SyncValueTypes
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

fun ModifierStackBuilder.text(value: () -> net.kyori.adventure.text.Component): ModifierStackBuilder {
    return this.textVanilla { value().vanilla() }
}

fun ModifierStackBuilder.textVanilla(value: () -> Component): ModifierStackBuilder {
    return push(
        ModifierTypes.text.resolveOrThrow()
            .createTypedModifier(TextModifierDataImpl(SourceValueProvider(value)))
    )
}

interface TextModifier : ModifierData<TextModifierNode>, SyncValueHolder<TextModifier>, CustomPacketPayload {

    val value: ValueProvider<Component>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/text").toMc()
        val TYPE: CustomPacketPayload.Type<TextModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextModifier> = StreamCodec.composite(
            RemoteValueProvider.STREAM_CODEC, { it.value as RemoteValueProvider<*> },
        ) { value ->
            TextModifierDataImpl(value as ValueProvider<Component>)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TextModifierNode : ModifierNode {

    var value: ValueProvider<Component>

}

class TextModifierDataImpl(
    override val value: ValueProvider<Component>,
) : TextModifier {

    override fun create(layoutNode: LayoutNode): TextModifierNode {
        return TextModifierNodeImpl(value)
    }

    override fun update(node: TextModifierNode) {
        node.value = value
    }

    override fun linkAndCreateRemote(layoutNode: LayoutNode): TextModifier {
        // TODO: find a cleaner solution
        return TextModifierDataImpl((value as Linkable<Component>).createLink(layoutNode, SyncValueTypes.component.resolveOrThrow()))
    }

}

class TextModifierNodeImpl(
    override var value: ValueProvider<Component>,
) : TextModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {
        if (value is Attachable<*>) {
            (value as Attachable<*>).attach(layoutNode)
        }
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
