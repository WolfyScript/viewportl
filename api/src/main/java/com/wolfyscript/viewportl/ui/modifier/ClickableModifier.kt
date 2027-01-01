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
    return push(ModifierTypes.clickable, ClickableModifierData(InteractionCallback.LocalInteractionCallback(onClick)))
}

/**
 * A clickable modifier: makes its node a click target.
 *
 */
interface ClickableModifier : CustomPacketPayload {

    val interactionCallback: InteractionCallback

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

class ClickableModifierData(
    override val interactionCallback: InteractionCallback = InteractionCallback.NoOpInteractionCallback,
) : ClickableModifier, ModifierData<ClickableModifierNodeImpl>, CustomPacketPayload {

    companion object {

        val ID: Identifier = Key.viewportl("clickable").toMc()
        val TYPE: CustomPacketPayload.Type<ClickableModifierData> = CustomPacketPayload.Type(ID)

        /**
         * Wire codec: a marker without any state. The local action is never encoded;
         * the interaction address (node id, clickable index) is derived by the client
         * from its own tree.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ClickableModifierData> = StreamCodec.of(
            { _, _ ->
                // Currently nothing to encode
            },
            {
                ClickableModifierData()
            }
        )

    }

    override fun create(layoutNode: LayoutNode): ClickableModifierNodeImpl {
        return ClickableModifierNodeImpl(interactionCallback)
    }

    override fun update(node: ClickableModifierNodeImpl) {
        node.interactionCallback = interactionCallback
    }

    override fun type(): CustomPacketPayload.Type<ClickableModifierData> = TYPE

}

class ClickableModifierNodeImpl(
    var interactionCallback: InteractionCallback
) : LifecycleAwareModifierNode(), MouseInteractionAwareModifierNode {

    override fun PointerEventScope.onClickInteraction(x: Int, y: Int) {
        interactionCallback.invoke()
    }

}

internal fun Registry<ModifierType<*, *>>.registerClickableModifier() {
    register(
        ModifierTypes.clickable.key.key,
        createModifierType(
            ClickableModifierData::class.java,
            ClickableModifierNodeImpl::class.java,
            ClickableModifierData.STREAM_CODEC
        )
    )
}
