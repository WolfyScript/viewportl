package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key

/**
 * A server-side link to a value provider.
 *
 * @param codec the type key of the value (e.g. the key of the associated modifier)
 * @param provider provides the current value of the link
 * @param revision bumped whenever the value changes, so clients can detect updates
 */
class ValueLink(
    val codec: Key,
    val provider: () -> Any?,
    val revision: Long
) {
}
