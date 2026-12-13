package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.ui.ValueProvider
import io.netty.buffer.ByteBuf
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.server.level.ServerPlayer
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Index of the view's syncable values.
 *
 * Threading: state producers run on the recomposer's `Dispatchers.Default` workers
 * (value registration via [registerUnder]/[unregister] during composition, and
 * [onStateChange] via the snapshot apply observer), while [syncValuesWithReceiver] runs on
 * the server thread (triggered by the client's [ValueSyncReady][com.wolfyscript.viewportl.network.ValueSyncReady]
 * ack). All mutable state shared across these threads is therefore concurrent: [byId] is a
 * [ConcurrentHashMap], [requireRefresh] is volatile, and [mustBeSynced] plus the inner sets
 * of [observedStateAssociatedProviders] are concurrent sets. Slight over/under-sync is
 * self-correcting: every recomposition batch ends with CompositionComplete -> client ack ->
 * sync, so a change interleaving with an in-flight sync is picked up by that batch's own
 * ack-sync. [observedStatesInValues] is only touched inside the [syncValuesWithReceiver]
 * call tree, which is confined to the server thread.
 */
class ValueProviderSyncIndex(val view: ComposedView) {

    private val byId = ConcurrentHashMap<UUID, Entry<*>>()
    private val observedStatesInValues = mutableSetOf<Any>()

    private val observedStateAssociatedProviders = ConcurrentHashMap<Any, MutableSet<UUID>>()

    @Volatile
    private var requireRefresh: Boolean = true
    private val mustBeSynced: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    internal fun requiresSync(): Boolean {
        return requireRefresh || mustBeSynced.isNotEmpty()
    }

    internal fun onCompositionBegin() {
    }

    internal fun onCompositionComplete() {
    }

    internal fun onStateChange(changed: Set<Any>) {
        if (requireRefresh) {
            return // No need to spend time iterating states when everything will be synced anyway
        }
        for (change in changed) {
            observedStateAssociatedProviders[change]?.let { associatedProvider ->
                mustBeSynced.addAll(associatedProvider)
            }
        }
    }

    internal fun syncValuesWithReceiver(playerId: UUID) {
        val minecraftServer = ScafallProvider.get().server?.minecraftServer
        val player = minecraftServer?.playerList?.getPlayer(playerId)
        if (player !is ServerPlayer) {
            return
        }

        observedStatesInValues.clear()
        observedStateAssociatedProviders.clear()

        val values: MutableMap<UUID, ValueUpdate.Value<*>> = mutableMapOf()
        val refresh = requireRefresh
        if (refresh) {
            for ((key, entry) in byId.entries) {
                collectSyncValueEntryTo(key, entry, values)
            }
            requireRefresh = false
        } else {
            for (key in mustBeSynced) {
                collectSyncValueEntryTo(key, byId[key] ?: continue, values)
            }
        }
        mustBeSynced.clear()
        ServerPlayNetworking.send(player, ValueUpdate(view.runtime.id, refresh, values))
    }

    private fun <T: Any> collectSyncValueEntryTo(key: UUID, valueEntry: Entry<T>, values: MutableMap<UUID, ValueUpdate.Value<*>>) {
        if (valueEntry.observationStatus == ObservationStatus.STATIC) {
            // Entries that were already observed to have no inputs can just be added as is
            val value = valueEntry.provider.value ?: return
            values[key] = ValueUpdate.Value(valueEntry.type.codec, value)
        } else {
            val observedStates = mutableListOf<Any>()
            Snapshot.observe(readObserver = {
                observedStates.add(it)
                observedStatesInValues.add(it)
            }) {
                val value = valueEntry.provider.value ?: return@observe
                values[key] = ValueUpdate.Value(valueEntry.type.codec, value)            }
            if (observedStates.isEmpty()) {
                valueEntry.observationStatus = ObservationStatus.STATIC
            } else {
                valueEntry.observationStatus = ObservationStatus.DYNAMIC
                for (state in observedStates) {
                    // Concurrent set: read by onStateChange (Default workers), written here (server thread)
                    observedStateAssociatedProviders.getOrPut(state) { ConcurrentHashMap.newKeySet() }.add(key)
                }
            }
        }
    }

    /**
     * Registers [provider] under a pre-assigned [id] (the uuid declared by the owning modifier's
     * [com.wolfyscript.viewportl.ui.SyncSlot]), so the value is synced under the same uuid the client
     * registered the codec for.
     */
    fun <T : Any> registerUnder(id: UUID, provider: ValueProvider<T>, valueType: ValueType<T>): Handle {
        byId[id] = Entry(provider, valueType)
        requireRefresh = true
        return Handle(id, this)
    }

    fun unregister(id: UUID) {
        byId.remove(id)
        requireRefresh = true
    }

    class Entry<T : Any>(
        val provider: ValueProvider<T>,
        val type: ValueType<T>,
        var observationStatus: ObservationStatus = ObservationStatus.UNKNOWN
    ) {
        override fun toString(): String {
            return "(provider: $provider, type: $type)"
        }
    }

    enum class ObservationStatus {

        UNKNOWN, DYNAMIC, STATIC;

        companion object {

            val STREAM_CODEC: StreamCodec<ByteBuf, ObservationStatus> = ByteBufCodecs.idMapper({
                ObservationStatus.entries[it]
            }, {
                it.ordinal
            })

        }

    }

    class Handle(
        val uuid: UUID,
        val sync: ValueProviderSyncIndex,
    ) {

        fun dispose() {
            sync.unregister(uuid)
        }

    }

}