package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueType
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
 * Appends a texture modifier to the [ModifierStack] that displays the given [location] texture in every state.
 *
 * The same texture is used while the node is enabled, disabled, and focused.
 *
 * @param location The [Key] pointing to the texture displayed regardless of the node's state.
 * @return This [ModifierStackBuilder] with the texture modifier appended to the end of the stack.
 */
fun ModifierStackBuilder.texture(location: Key): ModifierStackBuilder =
    push(location, location, location)

/**
 * Appends a texture modifier to the [ModifierStack] that displays the given [location] texture while the node
 * is enabled or disabled, and the given [focused] texture while the node is focused.
 *
 * @param location The [Key] pointing to the texture displayed while the node is enabled or disabled.
 * @param focused The [Key] pointing to the texture displayed while the node is focused.
 * @return This [ModifierStackBuilder] with the texture modifier appended to the end of the stack.
 */
fun ModifierStackBuilder.texture(location: Key, focused: Key): ModifierStackBuilder =
    push(location, location, focused)

/**
 * Appends a texture modifier to the [ModifierStack] that selects the displayed texture based on the node's state.
 *
 * @param enabled The [Key] pointing to the texture displayed while the node is enabled.
 * @param disabled The [Key] pointing to the texture displayed while the node is disabled.
 * @param focused The [Key] pointing to the texture displayed while the node is focused.
 * @return This [ModifierStackBuilder] with the texture modifier appended to the end of the stack.
 */
fun ModifierStackBuilder.texture(enabled: Key, disabled: Key = enabled, focused: Key = enabled): ModifierStackBuilder =
    push(enabled, disabled, focused)

fun ModifierStackBuilder.texture(enabled: () -> Identifier, disabled: () -> Identifier = enabled, focused: () -> Identifier = enabled): ModifierStackBuilder =
    push(enabled, disabled, focused)

private fun ModifierStackBuilder.push(enabled: () -> Identifier, disabled: () -> Identifier, focused: () -> Identifier): ModifierStackBuilder {
    return push(
        ModifierTypes.texture.resolveOrThrow().createTypedModifier(
            TextureModifierDataImpl(
                SyncSlot.local(TextureModifier.IdentifierType, SourceValueProvider(enabled)),
                SyncSlot.local(TextureModifier.IdentifierType, SourceValueProvider(disabled)),
                SyncSlot.local(TextureModifier.IdentifierType, SourceValueProvider(focused)),
            )
        )
    )
}

private fun ModifierStackBuilder.push(enabled: Identifier, disabled: Identifier, focused: Identifier): ModifierStackBuilder {
    return push({ enabled }, { disabled }, { focused })
}

private fun ModifierStackBuilder.push(enabled: Key, disabled: Key, focused: Key): ModifierStackBuilder {
    return push(enabled.toMc(), disabled.toMc(), focused.toMc())
}

interface TextureModifier : ModifierData<TextureModifierNode>, SyncedModifierData<TextureModifierNode>, CustomPacketPayload {

    val enabled: SyncSlot<Identifier>
    val disabled: SyncSlot<Identifier>
    val focused: SyncSlot<Identifier>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/texture").toMc()
        val TYPE: CustomPacketPayload.Type<TextureModifier> = CustomPacketPayload.Type(ID)

        val IdentifierType = ValueType(Identifier.STREAM_CODEC, Identifier::class.java)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextureModifier> = StreamCodec.composite(
            SyncSlot.codec(IdentifierType), { it.enabled },
            SyncSlot.codec(IdentifierType), { it.disabled },
            SyncSlot.codec(IdentifierType), { it.focused }
        ) { enabled, disabled, focused ->
            TextureModifierDataImpl(enabled, disabled, focused)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TextureModifierNode : ModifierNode {

    val view: View
    var enabled: ValueProvider<Identifier>
    var disabled: ValueProvider<Identifier>
    var focused: ValueProvider<Identifier>

}

class TextureModifierDataImpl(
    override var enabled: SyncSlot<Identifier>,
    override var disabled: SyncSlot<Identifier>,
    override var focused: SyncSlot<Identifier>,
) : TextureModifier {


    override fun create(layoutNode: LayoutNode): TextureModifierNode {
        return TextureModifierNodeImpl(
            enabled.resolveProvider(layoutNode.view),
            disabled.resolveProvider(layoutNode.view),
            focused.resolveProvider(layoutNode.view)
        )
    }

    override fun update(node: TextureModifierNode) {
        node.enabled = enabled.resolveProvider(node.view)
        node.disabled = disabled.resolveProvider(node.view)
        node.focused = focused.resolveProvider(node.view)
    }

    override fun syncSlots(): List<SyncSlot<*>> = listOf(enabled, disabled, focused)

}

class TextureModifierNodeImpl(
) : TextureModifierNode, ClientDrawModifierNode {
    override var enabled: ValueProvider<Identifier>,
    override var disabled: ValueProvider<Identifier>,
    override var focused: ValueProvider<Identifier>,

    override val drawerKey: Key = ClientDrawerKeys.texture

    override fun onAttach(layoutNode: LayoutNode) {

    }

    override fun onDetach() {

    }

}

internal fun Registry<ModifierType<*, *>>.registerTextureModifier() {
    register(
        ModifierTypes.texture.key.key,
        createModifierType(TextureModifier::class.java, TextureModifierNode::class.java, TextureModifier.STREAM_CODEC)
    )
}
