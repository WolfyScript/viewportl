package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key

/**
 * A server-side link to an interaction (e.g. a click handler).
 *
 * The [provider] is invoked on the server when the client reports that the
 * associated interaction was triggered (via [InvokeInteraction]).
 *
 * @param codec the type key of the interaction (e.g. the key of the associated modifier)
 * @param provider invoked when the interaction is triggered on the client
 * @param revision bumped whenever the interaction is re-registered
 */
class InteractionLink(
    val codec: Key,
    val provider: () -> Unit,
    val revision: Long
) {
}
