package com.wolfyscript.viewportl.network

/**
 * C2S: Requests the current value of the value-providing modifier at
 * [nodeId]/[valueIndex] from the server.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] that owns the value
 * @param nodeId the id of the node that provides the value
 * @param valueIndex the index of the value-providing modifier within the node's modifier
 *        stack (counting only value-providing modifiers, in stack order)
 */
class FetchValue(
    val runtimeId: Long,
    val nodeId: Long,
    val valueIndex: Int,
)
