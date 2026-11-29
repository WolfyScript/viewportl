package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.network.LinkId
import com.wolfyscript.viewportl.viewportl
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
fun ModifierStackBuilder.clickable(onClick: () -> Unit): ModifierStackBuilder =
    push(ModifierTypes.clickable, ClickableModifierDataImpl(onClick))

/**
 * The receiver scope for click interaction callbacks.
 */
interface PointerEventScope

/**
 * Modifier data for a clickable node.
 *
 * The data is wire-encodable: when a node's content is synced to a remote viewer, the
 * owning [LinkIndex][com.wolfyscript.viewportl.network.LinkIndex] registers an
 * [interaction link][com.wolfyscript.viewportl.network.InteractionLink] for this modifier
 * and only the resulting [linkId] crosses the network (the [onClick] lambda never does).
 *
 * On the client the decoded data carries the [linkId] and no action: clicks are
 * hit-tested locally and reported back to the server via
 * [InvokeInteraction][com.wolfyscript.viewportl.network.InvokeInteraction].
 */
interface ClickableModifier : ModifierData<ClickableModifierNode>, CustomPacketPayload {

    /**
     * The id of the interaction link this modifier is registered under on the server,
     * or `null` when it has not been synced yet.
     */
    var linkId: LinkId?

}

interface ClickableModifierNode : ModifierNode {

    /**
     * The id of the interaction link this node's click is registered under on the server,
     * or `null` when it has not been synced yet.
     */
    var linkId: LinkId?

    fun PointerEventScope.onClickInteraction(x: Int, y: Int)

}

class ClickableModifierDataImpl(
    override var linkId: LinkId? = null,
    private val onClick: (() -> Unit)? = null,
) : ClickableModifier {

    constructor(onClick: () -> Unit) : this(null, onClick)

    companion object {

        val ID: Identifier = Key.viewportl("clickable").toMc()
        val TYPE: CustomPacketPayload.Type<ClickableModifierDataImpl> = CustomPacketPayload.Type(ID)

        /**
         * Wire codec: only the [linkId] is encoded, the local action is not.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ClickableModifierDataImpl> = StreamCodec.of(
            { output, data ->
                output.writeBoolean(data.linkId != null)
                data.linkId?.let { LinkId.STREAM_CODEC.encode(output, it) }
            },
            { input ->
                val linkId = if (input.readBoolean()) {
                    LinkId.STREAM_CODEC.decode(input)
                } else {
                    null
                }
                ClickableModifierDataImpl(linkId)
            }
        )

    }

    /**
     * Creates the server-side action to invoke when the link is triggered.
     */
    fun createInteractionProvider(): () -> Unit {
        return { invoke() }
    }

    private fun invoke() {
        onClick?.invoke()
    }

    override fun create(): ClickableModifierNode {
        return ClickableModifierNodeImpl(linkId, onClick)
    }

    override fun update(node: ClickableModifierNode) {
        node.linkId = linkId
        // Refresh the action with the latest composition's lambda (server side only;
        // client-decoded data carries no action).
        if (onClick != null) {
            (node as? ClickableModifierNodeImpl)?.updateAction(onClick)
        }
    }

    override fun type(): CustomPacketPayload.Type<ClickableModifierDataImpl> = TYPE

}

class ClickableModifierNodeImpl(
    override var linkId: LinkId? = null,
    private var action: (() -> Unit)? = null,
) : ClickableModifierNode {

    fun updateAction(action: () -> Unit) {
        this.action = action
    }

    override fun onAttach() {
    }

    override fun onDetach() {
    }

    override fun PointerEventScope.onClickInteraction(x: Int, y: Int) {
        action?.invoke()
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
