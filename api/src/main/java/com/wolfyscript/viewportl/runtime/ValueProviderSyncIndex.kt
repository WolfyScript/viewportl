package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.TypedValue
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.ui.ValuePhase
import com.wolfyscript.viewportl.ui.ValueProvider
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.server.level.ServerPlayer
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 *
 */
class ValueProviderSyncIndex(val view: ComposedView) {

    private val byId = ConcurrentHashMap<UUID, Entry<*>>()
    private val observedStatesInValues = mutableSetOf<Any>()
    private val readStatesInValuesObserver: (Any) -> Unit = observedStatesInValues::add

    private var requiresSync: Boolean = true

    internal fun requiresSync(): Boolean {
        return requiresSync
    }

    internal fun onStateChange(changed: Set<Any>) {
        for (change in changed) {
            if (change in observedStatesInValues) {
                requiresSync = true
                return
            }
        }
    }

    internal fun sendValuesToReceiver(playerId: UUID) {
        val player = ScafallProvider.get().server?.minecraftServer?.playerList?.getPlayer(playerId)
        if (player !is ServerPlayer) {
            return
        }

        requiresSync = false
        observedStatesInValues.clear()
        Snapshot.observe(readObserver = readStatesInValuesObserver) {
            val values: Map<UUID, TypedValue<*>> = buildMap {
                for ((key, entry) in byId) {
                    entry.provider.value?.let { value ->
                        createTypedValue(entry.type, value)?.let {
                            put(key, it)
                        }
                    }
                }
            }
            ServerPlayNetworking.send(player, ValueUpdate(view.runtime.id, values))
        }

    }

    private fun <T : Any> createTypedValue(type: ValueType<T>, value: Any): TypedValue<T>? {
        if (type.clazz.isInstance(value)) {
            return TypedValue(type, type.clazz.cast(value))
        }
        return null
    }

    fun <T : Any> register(provider: ValueProvider<T>, valueType: ValueType<T>): Handle {
        val id = UUID.randomUUID()
        byId[id] = Entry(provider, valueType)
        return Handle(id, this)
    }

    fun unregister(id: UUID) {
        byId.remove(id)
    }

    fun getValueInPhase(id: UUID, valuePhase: ValuePhase): Any? {
        val entry = byId[id] ?: return null
        val value = view.getValueDuringPhase(entry.provider, valuePhase)
        return value
    }

    class Entry<T : Any>(
        val provider: ValueProvider<T>,
        val type: ValueType<T>,
    ) {
        override fun toString(): String {
            return "(provider: $provider, type: $type)"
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