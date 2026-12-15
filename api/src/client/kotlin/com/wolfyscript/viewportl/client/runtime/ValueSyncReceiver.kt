package com.wolfyscript.viewportl.client.runtime

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.GlobalValueSyncCodecs
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.ui.ValueProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.iterator

/**
 * Receives synced value updates on the client and caches the decoded values.
 */
interface ValueSyncReceiver {

    /**
     * Caches the decoded values of a [ValueUpdate].
     *
     * When [refresh] is true, uuids that are not part of this batch are evicted (their codec and cached
     * value become stale). An uuid without a registered entry is skipped (the ValueSyncReady ack
     * ordering guarantee should prevent this).
     */
    fun updateValues(refresh: Boolean, values: Map<UUID, ValueUpdate.Value<*>>)

    /**
     * Returns the cached value for [id], or null when it is unknown or has not been decoded yet.
     */
    fun <T : Any> getValue(id: UUID): T?

    /**
     * Associates [codec] and [clazz] with the value uuid [id] so [updateValues] can decode the opaque
     * bytes received for it. Called when synced modifier data is applied on the client (see
     * [com.wolfyscript.viewportl.ui.LayoutNode]). Re-registering the same uuid
     * is idempotent (the existing entry, including any cached value, is kept).
     */
    fun <T : Any> registerSyncValue(id: UUID, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, clazz: Class<T>)

    /**
     * Returns a client-only [ValueProvider] for the value uuid [id], registering [valueType]'s codec if
     * needed. This is the only sanctioned way to obtain a [RemoteValueProvider]; the server never uses it.
     */
    fun <T : Any> remoteValueProvider(id: UUID, valueType: ValueType<T>): ValueProvider<T>

    /**
     * Drops all registered codecs and cached values, e.g. when the composition is cleared, so a new
     * composition starts clean.
     */
    fun clear()

}

/**
 * Simple [ValueSyncReceiver] that caches the decoded values snapshot-backed.
 *
 * The values are stored in [MutableState]s, so reads inside a
 * [androidx.compose.runtime.snapshots.Snapshot.observe] block record the value's state object,
 * and the writes performed by [updateValues] are recorded in the snapshot system. The caller is
 * responsible for dispatching the snapshot apply notifications after applying a batch (via
 * [androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications]), so that registered
 * apply observers (e.g. the view's layout/draw invalidation) can react to the changes.
 */
class SnapshotValueSyncReceiver : ValueSyncReceiver {

    private val valuesById = ConcurrentHashMap<UUID, Entry<*>>()

    override fun updateValues(refresh: Boolean, values: Map<UUID, ValueUpdate.Value<*>>) {
        if (refresh) {
            // Evict codecs/values for uuids that are no longer part of the composition.
            // This is essential to keep existing values intact during the refresh
            val iter = valuesById.keys.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (!values.keys.contains(entry)) {
                    GlobalValueSyncCodecs.unregisterCodec(entry)
                    iter.remove()
                }
            }
        }
        for ((id, value) in values) {
            val entry = valuesById[id]
            if (entry == null) {
                ScafallProvider.get().logger.warn(
                    "[SimpleValueSyncReceiver] No codec registered for value uuid {}; skipping", id
                )
                continue
            }
            if (entry.clazz.isInstance(value.value)) {
                entry.state.value = value.value
            } else {
                throw IllegalStateException("Failed to update value $value: Type mismatch. Expected ${entry.clazz} got ${value.value.javaClass}")
            }
        }
    }

    override fun <T : Any> getValue(id: UUID): T? {
        val entry = valuesById[id] ?: return null
        // The cached value was produced by the codec registered for this uuid, so the cast is safe.
        @Suppress("UNCHECKED_CAST")
        return getTypedValue(entry) as T?
    }

    private fun <T: Any> getTypedValue(entry: Entry<T>): T? {
        val value = entry.state.value ?: return null
        return entry.clazz.cast(value)
    }

    override fun <T : Any> registerSyncValue(
        id: UUID,
        codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
        clazz: Class<T>,
    ) {
        GlobalValueSyncCodecs.registerCodec(id, codec)
        valuesById.compute(id) { _, existing ->
            if (existing != null && existing.clazz == clazz) existing else Entry(codec, clazz)
        }
    }

    override fun <T : Any> remoteValueProvider(id: UUID, valueType: ValueType<T>): ValueProvider<T> {
        registerSyncValue(id, valueType.codec, valueType.clazz)
        return RemoteValueProvider(id, this)
    }

    override fun clear() {
        GlobalValueSyncCodecs.clear(valuesById.keys)
        valuesById.clear()
    }

    class Entry<T : Any>(
        val codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
        val clazz: Class<T>,
        val state: MutableState<Any?> = mutableStateOf<Any?>(null, structuralEqualityPolicy()),
    )

}