package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Applies the [textFieldContent][TextFieldContentModifier] modifier to the stack.
 *
 * The [TextField][com.wolfyscript.viewportl.foundation.TextField] composable applies this
 * modifier to its inner box. Use it directly only when composing a custom text field.
 */
fun ModifierStackBuilder.textFieldContent(): ModifierStackBuilder {
    return push(
        ModifierTypes.textFieldContent.resolveOrThrow()
            .createTypedModifier(TextFieldContentModifierDataImpl)
    )
}

/**
 * A marker modifier that turns its node into the drawing carrier of a text field's content.
 *
 * It carries no state of its own: everything it renders (the synced text, the placeholder,
 * the colors, the client-side cursor/selection/scroll state) is read from the
 * [TextInputModifierNode][com.wolfyscript.viewportl.ui.modifier.TextInputModifierNode] of the
 * parent node.
 */
interface TextFieldContentModifier : ModifierData<TextFieldContentModifierNode>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("modifier/text_field_content").toMc()
        val TYPE: CustomPacketPayload.Type<TextFieldContentModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextFieldContentModifierDataImpl> =
            StreamCodec.unit(TextFieldContentModifierDataImpl)

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

/**
 * The [ModifierNode] part of the [TextFieldContentModifier]: a drawable carrier that resolves
 * the parent node's [TextInputModifierNode] at draw time.
 */
interface TextFieldContentModifierNode : ModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key
        get() = ClientDrawerKeys.textInput

}

/**
 * The singleton [TextFieldContentModifier] data: the modifier is a stateless marker
 * (see [TextFieldContentModifier.STREAM_CODEC]).
 */
object TextFieldContentModifierDataImpl : TextFieldContentModifier {

    override fun create(layoutNode: LayoutNode): TextFieldContentModifierNode {
        return TextFieldContentModifierNodeImpl()
    }

    override fun update(node: TextFieldContentModifierNode) {
        // The modifier is a stateless marker; nothing to update.
    }

}

class TextFieldContentModifierNodeImpl : LifecycleAwareModifierNode(), TextFieldContentModifierNode {

}

internal fun Registry<ModifierType<*, *>>.registerTextFieldContentModifier() {
    register(
        ModifierTypes.textFieldContent.key.key,
        createModifierType(
            TextFieldContentModifierDataImpl::class.java,
            TextFieldContentModifierNode::class.java,
            TextFieldContentModifier.STREAM_CODEC
        )
    )
}