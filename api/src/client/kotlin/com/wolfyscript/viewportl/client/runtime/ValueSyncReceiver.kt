package com.wolfyscript.viewportl.client.runtime

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import com.wolfyscript.scafall.Scafall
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
     * [refresh] is informational ("this batch carries all current values"); it never evicts codecs or
     * cached values. Eviction is owned by [clear], which runs on every CompositionInit/CompositionClear.
     * An uuid without a registered entry is skipped (the codec registry may lag behind the tree sync).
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
    fun <T : Any> registerSyncValue(id: UUID, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, clazz: Class<T>, initialValue: T? = null)

    /**
     * Returns a client-only [ValueProvider] for the value uuid [id], registering [valueType]'s codec if
     * needed. This is the only sanctioned way to obtain a [RemoteValueProvider]; the server never uses it.
     */
    fun <T : Any> remoteValueProvider(id: UUID, valueType: ValueType<T>, initialValue: T? = null): ValueProvider<T>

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
        // refresh is informational: eviction is owned by clear(), which brackets every open/close via
        // CompositionInit/CompositionClear. Evicting here would let a stale or empty refresh wipe the
        // codecs a (re)opened composition just registered.
        for ((id, value) in values) {
            val entry = valuesById[id]
            if (entry == null) {
                Scafall.get().logger.warn(
                    "[SimpleValueSyncReceiver] No codec registered for value uuid {}; skipping", id
                )
                continue
            }
            entry.updateValue(value.value)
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
        initialValue: T?
    ) {
        valuesById.compute(id) { _, existing ->
            if (existing != null && existing.clazz == clazz) existing else Entry(clazz, initialValue)
        }
    }

    override fun <T : Any> remoteValueProvider(id: UUID, valueType: ValueType<T>, initialValue: T?): ValueProvider<T> {
        registerSyncValue(id, valueType.codec, valueType.clazz, initialValue)
        return RemoteValueProvider(id, this)
    }

    override fun clear() {
        GlobalValueSyncCodecs.clear(valuesById.keys)
        valuesById.clear()
    }

    class Entry<T : Any>(
        val clazz: Class<T>,
        val initialValue: T? = null,
        val state: MutableState<T?> = mutableStateOf(initialValue, structuralEqualityPolicy()),
    ) {

        internal fun updateValue(newValue: Any?) {
            if (clazz.isInstance(newValue)) {
                state.value = clazz.cast(newValue)
            } else {
                throw IllegalStateException("Failed to update value $newValue: Type mismatch. Expected $clazz got ${newValue?.javaClass}")
            }
        }

    }

}