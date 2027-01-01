package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.viewportl.network.GlobalValueSyncCodecs
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.*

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
    val initialValue: T? = null,
    val codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
    val clazz: Class<T>,
) {

    /** The plain local [ValueType] carrier pairing [codec] with [clazz]. */
    val valueType: ValueType<T> = ValueType(codec, clazz)

    /**
     * Resolves the typed provider for the current side: on the client (a [com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver] view) it
     * returns a receiver-bound [com.wolfyscript.viewportl.client.runtime.RemoteValueProvider]; on the server it returns the reactive [source].
     */
    fun resolveProvider(view: View): ValueProvider<T> = view.resolveValueProvider(this)

    companion object {

        fun <T : Any> codec(type: ValueType<T>): StreamCodec<in RegistryFriendlyByteBuf, SyncSlot<T>> {
            return object : StreamCodec<RegistryFriendlyByteBuf, SyncSlot<T>> {

                override fun encode(output: RegistryFriendlyByteBuf, value: SyncSlot<T>) {
                    UUIDUtil.STREAM_CODEC.encode(output, value.uuid)
                    if (value.initialValue != null) {
                        ByteBufCodecs.BOOL.encode(output, true)
                        value.codec.encode(output, value.initialValue)
                    } else {
                        ByteBufCodecs.BOOL.encode(output, false)
                    }
                }

                override fun decode(input: RegistryFriendlyByteBuf): SyncSlot<T> {
                    val uuid = UUIDUtil.STREAM_CODEC.decode(input)
                    // Register them here for now. It just works!
                    // The GlobalValueSyncCodecs should be modified by the network thread only anyway (except for clear) and is using a concurrent map, so this is safe.
                    GlobalValueSyncCodecs.registerCodec(uuid, type.codec)
                    val hasValue = input.readBoolean()
                    if (hasValue) {
                        val initialValue = type.codec.decode(input)
                        return remote(uuid,  type, initialValue)
                    }
                    return remote(uuid, type)
                }
            }

        }

        /**
         * Server side: fresh uuid + reactive [source]. The value type is declared by [codec] and the
         * reified type argument (useful when no pre-made [ValueType] constant exists).
         */
        inline fun <reified T : Any> local(
            codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
            source: ValueProvider<T>,
            initialValue: @DisallowComposableCalls () -> T? = { source.value },
        ): SyncSlot<T> =
            Snapshot.withoutReadObservation {
                SyncSlot(UUID.randomUUID(), source, initialValue(), codec, T::class.java)
            }

        /**
         * Server side: fresh uuid + reactive [source], with the value type taken from a pre-made
         * [valueType] (e.g. a modifier's companion constant, shared with the wire codec).
         */
        fun <T : Any> local(valueType: ValueType<T>, source: ValueProvider<T>, initialValue: @DisallowComposableCalls () -> T? = { source.value }): SyncSlot<T> =
            Snapshot.withoutReadObservation {
                SyncSlot(UUID.randomUUID(), source, initialValue(), valueType.codec, valueType.clazz)
            }

        /**
         * Wire/client side: no source; codec+clazz come from the [valueType] declaration.
         */
        fun <T : Any> remote(uuid: UUID, valueType: ValueType<T>, initialValue: T? = null): SyncSlot<T> =
            Snapshot.withoutReadObservation {
                SyncSlot(uuid, null, initialValue, valueType.codec, valueType.clazz)
            }

    }

}