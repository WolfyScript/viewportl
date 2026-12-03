package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.ui.ValueProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class ValueSync(val view: ComposedView) {

    private val byId = ConcurrentHashMap<UUID, Entry<*>>()

    fun <T: Any> register(provider: ValueProvider<T>, streamCodec: StreamCodec<RegistryFriendlyByteBuf, T>): Handle {
        val id = UUID.randomUUID()
        byId[id] = Entry(provider, streamCodec)
        return Handle(id, this)
    }

    fun unregister(id: UUID) {
        byId.remove(id)
    }

    class Entry<T: Any>(
        val provider: ValueProvider<T>,
        val streamCodec: StreamCodec<RegistryFriendlyByteBuf, T>
    )

    class Handle(
        val uuid: UUID,
        val sync: ValueSync
    ) {

        fun dispose() {
            sync.unregister(uuid)
        }

    }

}