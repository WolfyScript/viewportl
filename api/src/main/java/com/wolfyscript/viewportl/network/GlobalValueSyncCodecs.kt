package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * A global registry that holds the active codecs associated with any [UUID] across all remote runtimes & views.
 */
object GlobalValueSyncCodecs {

    private val codecById = ConcurrentHashMap<UUID, StreamCodec<in RegistryFriendlyByteBuf, *>>()

    internal fun registerCodec(id: UUID, codec: StreamCodec<in RegistryFriendlyByteBuf, *>) {
        codecById[id] = codec
    }

    internal fun unregisterCodec(id: UUID) {
        codecById.remove(id)
    }

    internal fun clear(ids: Set<UUID>) {
        ids.forEach { codecById.remove(it) }
    }

    internal fun getCodecById(id: UUID): StreamCodec<in RegistryFriendlyByteBuf, *>? {
        return codecById[id]
    }

}