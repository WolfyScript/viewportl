package com.wolfyscript.viewportl.client.runtime

import com.wolfyscript.viewportl.ui.ValueProvider
import java.util.UUID

/**
 * Client-only read handle for a synced value.
 *
 * It is bound to the [ValueSyncReceiver] that received the value and reads it through
 * [ValueSyncReceiver.getValue]. Obtain instances via [ValueSyncReceiver.remoteValueProvider]
 */
class RemoteValueProvider<T: Any> internal constructor(
    private val id: UUID,
    private val receiver: ValueSyncReceiver,
) : ValueProvider<T> {

    override val value: T?
        get() = receiver.getValue(id)

}