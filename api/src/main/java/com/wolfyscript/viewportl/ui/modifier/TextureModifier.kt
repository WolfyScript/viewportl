package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.identifier.toKey
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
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
fun ModifierStackBuilder.texture(enabled: Key, disabled: Key, focused: Key): ModifierStackBuilder =
    push(enabled, disabled, focused)

fun ModifierStackBuilder.textureRaw(enabled: Key, disabled: Key = enabled, focused: Key = enabled): ModifierStackBuilder {
    return push(ModifierTypes.texture.resolveOrThrow().createTypedModifier(TextureModifierDataImpl(enabled, disabled, focused, false)))
}

private fun ModifierStackBuilder.push(enabled: Key, disabled: Key, focused: Key): ModifierStackBuilder {
    return push(
        ModifierTypes.texture.resolveOrThrow().createTypedModifier(TextureModifierDataImpl(enabled, disabled, focused))
    )
}

interface TextureModifier : ModifierData<TextureModifierNode>, CustomPacketPayload {

    val enabled: Key
    val disabled: Key
    val focused: Key
    val sprite: Boolean

    companion object {

        val ID: Identifier = Key.viewportl("modifier/texture").toMc()
        val TYPE: CustomPacketPayload.Type<TextureModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextureModifier> = StreamCodec.composite(
            Identifier.STREAM_CODEC, { it.enabled.toMc() },
            Identifier.STREAM_CODEC, { it.disabled.toMc() },
            Identifier.STREAM_CODEC, { it.focused.toMc() },
            ByteBufCodecs.BOOL, TextureModifier::sprite
        ) { enabled, disabled, focused, sprite ->
            TextureModifierDataImpl(enabled.toKey(), disabled.toKey(), focused.toKey(), sprite)
        }
    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface TextureModifierNode : ModifierNode {

    var enabled: Key
    var disabled: Key
    var focused: Key
    var sprite: Boolean

}

class TextureModifierDataImpl(
    override var enabled: Key,
    override var disabled: Key,
    override var focused: Key,
    override val sprite: Boolean = true,
) : TextureModifier {


    override fun create(layoutNode: LayoutNode): TextureModifierNode {
        return TextureModifierNodeImpl(enabled, disabled, focused, sprite)
    }

    override fun update(node: TextureModifierNode) {
        node.enabled = enabled
        node.disabled = disabled
        node.focused = focused
        node.sprite = sprite
    }

}

class TextureModifierNodeImpl(
    override var enabled: Key,
    override var disabled: Key,
    override var focused: Key,
    override var sprite: Boolean,
) : TextureModifierNode {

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
