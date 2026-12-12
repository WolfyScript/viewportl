package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.network.ValueType
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

/**
 * Bundles a [ValueProvider] with the [StreamCodec] and [Class] of its value type, so a
 * [com.wolfyscript.viewportl.ui.modifier.SyncValueHolder] modifier declares each of its value slots in a
 * single place and reuses that declaration on both sides of the sync:
 *
 * - Server side ([link]) registers the provider in the value sync index (which encodes the provider's
 *   values with [codec]) and returns the uuid-only [RemoteValueProvider] to embed in the remote modifier
 *   that is sent to the client.
 * - Client side ([register]) associates [codec] with the provider's uuid, so the [ValueSyncReceiver] can
 *   decode the opaque value bytes it later receives for that uuid.
 *
 * The [codec] is code, not data: it never travels on the wire. Both sides already possess the same codec
 * (viewportl is a shared library); a slot only tells each side which codec applies to a given value uuid.
 * This is what lets third-party modifier types carry their own value types without a registry.
 */
class SyncSlot<T : Any>(
    val provider: ValueProvider<T>,
    val codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
    val clazz: Class<T>,
) {

    /**
     * Server side: registers [provider] in the value sync index and returns the uuid-only
     * [RemoteValueProvider] to embed in the remote modifier.
     */
    fun link(layoutNode: LayoutNode): RemoteValueProvider<T> =
        (provider as? Linkable<T>)?.createLink(layoutNode, ValueType(codec, clazz))
            ?: throw IllegalStateException("Cannot link non-linkable provider: $provider of type $clazz with codec $codec")

    /**
     * Client side: registers this slot's [codec] under the provider's uuid so the receiver can decode the
     * opaque value bytes for it. A no-op when the provider is not a [RemoteValueProvider] (e.g. on the
     * server) or does not carry a uuid (yet). Re-registering the same uuid is idempotent.
     */
    fun register(receiver: ValueSyncReceiver) {
        val remote = provider as? RemoteValueProvider<*> ?: return
        receiver.registerSyncValue(remote.id, codec, clazz)
    }

}