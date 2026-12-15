package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

/**
 * A single synced value slot declared by a [com.wolfyscript.viewportl.ui.modifier.SyncedModifierData]
 * modifier. It bundles the value's [uuid] with its optional server-side [source] provider and its
 * [codec]/[clazz], so both sides of the sync can use one declaration:
 *
 * - Server side: [source] is registered in the value sync index under [uuid] (see
 *   [com.wolfyscript.viewportl.runtime.NodeValueSyncHolder]); [resolveProvider] returns [source].
 * - Client side: [codec] is registered for [uuid], and [resolveProvider] returns a
 *   receiver-bound [com.wolfyscript.viewportl.client.runtime.RemoteValueProvider] that reads the decoded value from the [com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver].
 *
 * The [codec] is code, not data: it never travels on the wire. The wire carries only [uuid]; each side
 * pairs the uuid with its own codec+clazz from this declaration. This is what lets third-party modifier
 * types carry their own value types without a registry.
 */
class SyncSlot<T : Any>(
    val uuid: UUID,
    val source: ValueProvider<T>?,
    val codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
    val clazz: Class<T>,
) {

    /** The plain local [ValueType] carrier pairing [codec] with [clazz]. */
    val valueType: ValueType<T> = ValueType(codec, clazz)

    /**
     * Resolves the typed provider for the current side: on the client (a [com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver] view) it
     * returns a receiver-bound [com.wolfyscript.viewportl.client.runtime.RemoteValueProvider]; on the server it returns the reactive [source].
     */
    fun resolveProvider(view: View): ValueProvider<T> =
        (view as? ValueSyncReceiver)?.remoteValueProvider(uuid, valueType)
            ?: source
            ?: throw IllegalStateException("No source provider for sync value $uuid")

    companion object {

        /**
         * Server side: fresh uuid + reactive [source]. The value type is declared by [codec] and the
         * reified type argument (useful when no pre-made [ValueType] constant exists).
         */
        inline fun <reified T : Any> local(codec: StreamCodec<in RegistryFriendlyByteBuf, T>, source: ValueProvider<T>): SyncSlot<T> =
            SyncSlot(UUID.randomUUID(), source, codec, T::class.java)

        /**
         * Server side: fresh uuid + reactive [source], with the value type taken from a pre-made
         * [valueType] (e.g. a modifier's companion constant, shared with the wire codec).
         */
        fun <T : Any> local(valueType: ValueType<T>, source: ValueProvider<T>): SyncSlot<T> =
            SyncSlot(UUID.randomUUID(), source, valueType.codec, valueType.clazz)

        /**
         * Wire/client side: no source; codec+clazz come from the [valueType] declaration.
         */
        fun <T : Any> remote(uuid: UUID, valueType: ValueType<T>): SyncSlot<T> =
            SyncSlot(uuid, null, valueType.codec, valueType.clazz)

    }

}