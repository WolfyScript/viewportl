package com.wolfyscript.viewportl.network

/**
 * S2C: Signals that the value of a value [link] has changed on the server.
 *
 * @param revision the new revision of the link
 */
class ValueUpdate(
    val link: LinkId,
    val revision: Long
)
