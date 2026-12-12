package com.wolfyscript.viewportl.client.runtime

import com.wolfyscript.scafall.ScafallProvider
import io.netty.buffer.Unpooled
import net.minecraft.core.RegistryAccess
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Receives synced value updates on the client and caches the decoded values.
 *
 * Values travel on the wire as opaque, length-prefixed bytes (see
 * [com.wolfyscript.viewportl.network.ValueUpdate])
 * Each modifier registers the codec for its value uuid via [registerSyncValue] when it
 * attaches, and [updateValues] decodes each byte array with the codec registered for its uuid.
 */
interface ValueSyncReceiver {

    /**
     * Applies a batch of opaque, length-prefixed value bytes from a
     * [com.wolfyscript.viewportl.network.ValueUpdate].
     *
     * When [refresh] is true, uuids that are not part of this batch are evicted (their codec and cached
     * value become stale). Each byte array is decoded with the codec registered for its uuid. An uuid
     * without a registered codec is skipped.
     */
    fun updateValues(refresh: Boolean, values: Map<UUID, ByteArray>)

    /**
     * Returns the cached value for [id], or null when it is unknown or has not been decoded yet.
     */
    fun <T : Any> getValue(id: UUID): T?

    /**
     * Associates [codec] and [clazz] with the value uuid [id] so [updateValues] can decode the opaque
     * bytes received for it. Called at modifier attach time. Re-registering the same uuid
     * is idempotent (the existing entry, including any cached value, is kept).
     */
    fun <T : Any> registerSyncValue(id: UUID, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, clazz: Class<T>)

    /**
     * Drops all registered codecs and cached values, e.g. when the composition is cleared, so a new
     * composition starts clean.
     */
    fun clear()

}

class SimpleValueSyncReceiver(
    private val registryAccess: RegistryAccess,
) : ValueSyncReceiver {

    private val valuesById = ConcurrentHashMap<UUID, Entry<*>>()

    override fun updateValues(refresh: Boolean, values: Map<UUID, ByteArray>) {
        if (refresh) {
            // Evict codecs/values for uuids that are no longer part of the composition
            valuesById.keys.retainAll(values.keys)
        }
        for ((id, bytes) in values) {
            val entry = valuesById[id]
            if (entry == null) {
                // The ordering guarantee (codec registered at attach before the value update) should
                // prevent this. Log and skip defensively instead of crashing the network thread.
                ScafallProvider.get().logger.warn(
                    "[SimpleValueSyncReceiver] No codec registered for value uuid {}; skipping", id
                )
                continue
            }
            entry.value = decode(entry, bytes)
        }
    }

    override fun <T : Any> getValue(id: UUID): T? {
        val entry = valuesById[id] ?: return null
        // The cached value was produced by the codec registered for this uuid, so the cast is safe.
        @Suppress("UNCHECKED_CAST")
        return getTypedValue(entry) as T?
    }

    private fun <T: Any> getTypedValue(entry: Entry<T>): T? {
        val value = entry.value ?: return null
        return entry.clazz.cast(value)
    }

    override fun <T : Any> registerSyncValue(
        id: UUID,
        codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
        clazz: Class<T>,
    ) {
        valuesById.compute(id) { _, existing ->
            // Idempotent: keep an existing entry for the same slot (preserving any cached value)
            if (existing != null && existing.clazz == clazz) existing else Entry(codec, clazz)
        }
    }

    override fun clear() {
        valuesById.clear()
    }

    /**
     * Decodes [bytes] with the codec registered in [entry], against a [RegistryFriendlyByteBuf] carrying
     * the client's [registryAccess] (codecs that need registry access, e.g. some item components, resolve
     * against it).
     */
    @Suppress("UNCHECKED_CAST")
    private fun decode(entry: Entry<*>, bytes: ByteArray): Any {
        val buf = RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), registryAccess)
        val decoded: Any = (entry as Entry<Any>).codec.decode(buf)
        if (!entry.clazz.isInstance(decoded)) {
            throw IllegalArgumentException("Value $decoded is not a type of ${entry.clazz.name}")
        }
        return decoded
    }

    class Entry<T : Any>(
        val codec: StreamCodec<in RegistryFriendlyByteBuf, T>,
        val clazz: Class<T>,
        var value: Any? = null,
    )

}