package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.modifier.ClickableModifier
import com.wolfyscript.viewportl.ui.modifier.ClickableModifierNode
import com.wolfyscript.viewportl.ui.modifier.ModifierTypes
import com.wolfyscript.viewportl.ui.modifier.PointerEventScopeImpl
import java.util.UUID

/**
 * The server-side registry of all active links of a runtime.
 *
 * Links are created while the server syncs node content to a client:
 * - [value links][createNewValueLink] connect a client-side value to a server-side provider,
 * - [interaction links][createNewInteractionLink] connect a client-side interaction
 *   (e.g. a click) to a server-side handler.
 *
 * Only the [LinkId] identity crosses the network; the providers stay server-side.
 */
class LinkIndex {

    private val valueLinks: MutableMap<LinkId, ValueLink> = mutableMapOf()

    private val interactionLinks: MutableMap<LinkId, InteractionLink> = mutableMapOf()

    /**
     * Registers a new value link and returns its [LinkId].
     */
    fun createNewValueLink(type: Key, provider: () -> Any?): LinkId {
        val id = LinkId(UUID.randomUUID(), type)
        valueLinks[id] = ValueLink(type, provider, 0)
        return id
    }

    /**
     * Registers a new interaction link and returns its [LinkId].
     */
    fun createNewInteractionLink(type: Key, provider: () -> Unit): LinkId {
        val id = LinkId(UUID.randomUUID(), type)
        interactionLinks[id] = InteractionLink(type, provider, 0)
        return id
    }

    /**
     * Invokes the interaction registered under [link], if any.
     *
     * Unknown (e.g. stale) link ids are ignored.
     *
     * @param link the link id reported by the client
     * @param x the x coordinate of the interaction on the client (layout units)
     * @param y the y coordinate of the interaction on the client (layout units)
     */
    fun invokeInteraction(link: LinkId, x: Int, y: Int) {
        interactionLinks[link]?.provider()
    }

    /**
     * Assigns [interaction links][InteractionLink] to the [clickable][ClickableModifier]
     * modifiers of [node] that do not have one yet.
     *
     * Must be called before the node's content is encoded for the wire, so that the
     * [LinkId]s cross the network together with the node and are resolvable in this
     * index when the client reports an interaction.
     */
    fun linkify(node: LayoutNode) {
        val data = node.modifiers.data
        val modifierNodes = node.modifierStack.modifiers
        for (i in data.indices) {
            val clickable = data[i].value as? ClickableModifier ?: continue
            if (clickable.linkId == null) {
                val modifierNode = modifierNodes.getOrNull(i) as? ClickableModifierNode
                clickable.linkId = createNewInteractionLink(
                    ModifierTypes.clickable.key.key
                ) {
                    modifierNode?.let {
                        with(it) {
                            PointerEventScopeImpl().onClickInteraction(0, 0)
                        }
                    }
                }
            }
        }
    }

    fun getValueLink(id: LinkId): ValueLink? {
        return valueLinks[id]
    }

    fun getInteractionLink(id: LinkId): InteractionLink? {
        return interactionLinks[id]
    }

    /**
     * Removes all registered links (e.g. when the owning runtime is closed).
     */
    fun clear() {
        valueLinks.clear()
        interactionLinks.clear()
    }

}
