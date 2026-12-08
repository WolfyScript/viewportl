package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.TypedSyncValue
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.ui.ValuePhase
import com.wolfyscript.viewportl.ui.ValueProvider
import io.netty.buffer.ByteBuf
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.server.level.ServerPlayer
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 *
 */
class ValueProviderSyncIndex(val view: ComposedView) {

    private val byId = ConcurrentHashMap<UUID, Entry<*>>()
    private val observedStatesInValues = mutableSetOf<Any>()

    private val observedStateAssociatedProviders = ConcurrentHashMap<Any, MutableSet<UUID>>()

    private var requireRefresh: Boolean = true
    private val mustBeSynced: MutableSet<UUID> = mutableSetOf()

    internal fun requiresSync(): Boolean {
        return requireRefresh || mustBeSynced.isNotEmpty()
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
        val player = ScafallProvider.get().server?.minecraftServer?.playerList?.getPlayer(playerId)
        if (player !is ServerPlayer) {
            return
        }

        observedStatesInValues.clear()
        observedStateAssociatedProviders.clear()

        val values: MutableMap<UUID, TypedSyncValue<*>> = mutableMapOf()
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

    private fun collectSyncValueEntryTo(key: UUID, valueEntry: Entry<*>, values: MutableMap<UUID, TypedSyncValue<*>>) {
        if (valueEntry.observationStatus == ObservationStatus.STATIC) {
            // Entries that were already observed to have no inputs can just be added as is
            val value = valueEntry.provider.value ?: return
            val typed = createTypedValue(valueEntry.type, value) ?: return
            values[key] = typed
        } else {
            val observedStates = mutableListOf<Any>()
            Snapshot.observe(readObserver = {
                observedStates.add(it)
                observedStatesInValues.add(it)
            }) {
                val value = valueEntry.provider.value ?: return@observe
                val typed = createTypedValue(valueEntry.type, value) ?: return@observe
                values[key] = typed
            }
            if (observedStates.isEmpty()) {
                valueEntry.observationStatus = ObservationStatus.STATIC
            } else {
                valueEntry.observationStatus = ObservationStatus.DYNAMIC
                for (state in observedStates) {
                    observedStateAssociatedProviders.getOrPut(state) { mutableSetOf() }.add(key)
                }
            }
        }
    }

    private fun <T : Any> createTypedValue(type: ValueType<T>, value: Any): TypedSyncValue<T>? {
        if (type.clazz.isInstance(value)) {
            return TypedSyncValue(type, type.clazz.cast(value))
        }
        return null
    }

    fun <T : Any> register(provider: ValueProvider<T>, valueType: ValueType<T>): Handle {
        val id = UUID.randomUUID()
        byId[id] = Entry(provider, valueType)
        requireRefresh = true
        return Handle(id, this)
    }

    fun unregister(id: UUID) {
        byId.remove(id)
        requireRefresh = true
    }

    fun getValueInPhase(id: UUID, valuePhase: ValuePhase): Any? {
        val entry = byId[id] ?: return null
        val value = view.getValueDuringPhase(entry.provider, valuePhase)
        return value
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