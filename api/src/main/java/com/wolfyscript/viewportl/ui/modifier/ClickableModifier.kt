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
 * Adds a clickable modifier to this [ModifierStackBuilder], enabling the associated
 * [com.wolfyscript.viewportl.ui.Node] to respond to click events by invoking the provided callback.
 *
 * @param onClick The callback invoked when the node is clicked.
 * @return This [ModifierStackBuilder] with the clickable modifier appended to its data stack.
 */
fun ModifierStackBuilder.clickable(onClick: () -> Unit): ModifierStackBuilder {
    return push(ModifierTypes.clickable, ClickableModifierDataImpl(InteractionCallback.LocalInteractionCallback(onClick)))
}

/**
 * The receiver scope for click interaction callbacks.
 */
interface PointerEventScope

/**
 * Modifier data for a clickable node.
 *
 * The wire format is a **marker** without any state: when a node's content is synced to
 * a remote viewer, the client derives the interaction address from its own tree — the
 * owner node's [id][com.wolfyscript.viewportl.ui.LayoutNode.id] and this modifier's index
 * among the node's clickable modifiers — and reports interactions back to the server via
 * [InvokeInteraction][com.wolfyscript.viewportl.network.InvokeInteraction].
 */
interface ClickableModifier : ModifierData<ClickableModifierNode>, CustomPacketPayload {

    val interactionCallback: InteractionCallback

}

interface ClickableModifierNode : ModifierNode {

    var interactionCallback: InteractionCallback

    fun PointerEventScope.onClickInteraction(x: Int, y: Int)

}

interface InteractionCallback {

    fun invoke()

    data class LocalInteractionCallback(val onClick: () -> Unit) : InteractionCallback {

        override fun invoke() = onClick()

    }

    object NoOpInteractionCallback : InteractionCallback {

        override fun invoke() {}

    }

}

class ClickableModifierDataImpl(
    override val interactionCallback: InteractionCallback = InteractionCallback.NoOpInteractionCallback,
) : ClickableModifier, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("clickable").toMc()
        val TYPE: CustomPacketPayload.Type<ClickableModifierDataImpl> = CustomPacketPayload.Type(ID)

        /**
         * Wire codec: a marker without any state. The local action is never encoded;
         * the interaction address (node id, clickable index) is derived by the client
         * from its own tree.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ClickableModifierDataImpl> = StreamCodec.of(
            { _, _ ->
                // Currently nothing to encode
            },
            {
                ClickableModifierDataImpl()
            }
        )

    }

    override fun create(layoutNode: LayoutNode): ClickableModifierNode {
        return ClickableModifierNodeImpl(interactionCallback)
    }

    override fun update(node: ClickableModifierNode) {
        node.interactionCallback = interactionCallback
    }

    override fun type(): CustomPacketPayload.Type<ClickableModifierDataImpl> = TYPE

}

class ClickableModifierNodeImpl(
    override var interactionCallback: InteractionCallback,
) : ClickableModifierNode {

    override fun onAttach(layoutNode: LayoutNode) {
    }

    override fun onDetach() {
    }

    override fun PointerEventScope.onClickInteraction(x: Int, y: Int) {
        interactionCallback.invoke()
    }

}

class PointerEventScopeImpl() : PointerEventScope {


}

internal fun Registry<ModifierType<*, *>>.registerClickableModifier() {
    register(
        ModifierTypes.clickable.key.key,
        createModifierType(
            ClickableModifierDataImpl::class.java,
            ClickableModifierNode::class.java,
            ClickableModifierDataImpl.STREAM_CODEC
        )
    )
}
