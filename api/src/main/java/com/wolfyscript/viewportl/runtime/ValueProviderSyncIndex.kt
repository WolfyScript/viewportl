package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.ui.ValuePhase
import com.wolfyscript.viewportl.ui.ValueProvider
import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.RegistryAccess
import net.minecraft.network.RegistryFriendlyByteBuf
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
        val minecraftServer = ScafallProvider.get().server?.minecraftServer
        val player = minecraftServer?.playerList?.getPlayer(playerId)
        if (player !is ServerPlayer) {
            return
        }
        // Encoding goes through a RegistryFriendlyByteBuf (the value codecs are typed for it); the server's
        // registry access is the equivalent of what the packet buffer would have carried.
        val registryAccess = minecraftServer.registryAccess()

        observedStatesInValues.clear()
        observedStateAssociatedProviders.clear()

        val values: MutableMap<UUID, ByteArray> = mutableMapOf()
        val refresh = requireRefresh
        if (refresh) {
            for ((key, entry) in byId.entries) {
                collectSyncValueEntryTo(key, entry, values, registryAccess)
            }
            requireRefresh = false
        } else {
            for (key in mustBeSynced) {
                collectSyncValueEntryTo(key, byId[key] ?: continue, values, registryAccess)
            }
        }
        mustBeSynced.clear()
        ServerPlayNetworking.send(player, ValueUpdate(view.runtime.id, refresh, values))
    }

    private fun collectSyncValueEntryTo(key: UUID, valueEntry: Entry<*>, values: MutableMap<UUID, ByteArray>, registryAccess: RegistryAccess) {
        if (valueEntry.observationStatus == ObservationStatus.STATIC) {
            // Entries that were already observed to have no inputs can just be added as is
            val value = valueEntry.provider.value ?: return
            val bytes = encodeValueBytes(valueEntry.type, value, registryAccess) ?: return
            values[key] = bytes
        } else {
            val observedStates = mutableListOf<Any>()
            Snapshot.observe(readObserver = {
                observedStates.add(it)
                observedStatesInValues.add(it)
            }) {
                val value = valueEntry.provider.value ?: return@observe
                val bytes = encodeValueBytes(valueEntry.type, value, registryAccess) ?: return@observe
                values[key] = bytes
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

    /**
     * Encodes [value] into opaque, length-prefixed bytes with the locally-declared [ValueType.codec].
     * The client decodes these bytes with the codec it registered for the value's uuid; the codec itself
     * never travels on the wire. Returns null when [value] does not match the declared type.
     */
    private fun <T : Any> encodeValueBytes(type: ValueType<T>, value: Any, registryAccess: RegistryAccess): ByteArray? {
        if (!type.clazz.isInstance(value)) {
            return null
        }
        val buf = RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess)
        type.codec.encode(buf, type.clazz.cast(value))
        val bytes = ByteArray(buf.readableBytes())
        buf.readBytes(bytes)
        return bytes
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