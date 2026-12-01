package com.wolfyscript.viewportl.network

/**
 * S2C: Signals that the value at [nodeId]/[valueIndex] has changed on the server.
 *
 * First version: revision only. On receiving this, the client refetches the value via
 * [FetchValue].
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the value
 * @param nodeId the id of the node that provides the value
 * @param valueIndex the index of the value-providing modifier within the node's modifier
 *        stack (counting only value-providing modifiers, in stack order)
 * @param revision the new revision of the value
 */
class ValueUpdate(
    val runtimeId: Long,
    val nodeId: Long,
    val valueIndex: Int,
    val revision: Long,
)
