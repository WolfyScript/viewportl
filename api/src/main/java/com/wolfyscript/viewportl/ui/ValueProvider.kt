package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.runtime.View
import io.netty.buffer.ByteBuf
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

enum class ValuePhase {

    LAYOUT, RENDER, NONE;

    companion object {
        val STREAM_CODEC: StreamCodec<ByteBuf, ValuePhase> = ByteBufCodecs.idMapper(
            { ValuePhase.entries[it] },
            ValuePhase::ordinal
        )
    }
}

interface ValueProvider<T: Any> {

    val value: T?

}

interface Attachable<T: Any> {

    fun attach(node: LayoutNode)

    fun detach()

}

interface Linkable<T: Any> {

    fun createLink(layoutNode: LayoutNode, valueType: ValueType<T>) : RemoteValueProvider<T>

}

class SourceValueProvider<T: Any>(
    val supplier: () -> T
) : ValueProvider<T>, Linkable<T> {

    override val value: T
        get() = supplier()

    override fun createLink(layoutNode: LayoutNode, valueType: ValueType<T>): RemoteValueProvider<T> {
        val handle = layoutNode.valueSyncHolder?.createLink(layoutNode.view, this, valueType)
        if (handle != null) {
            // The value type does not travel on the wire: the client re-declares the codec for this uuid
            // at attach time (see SyncSlot), so only the uuid is needed here.
            return RemoteValueProvider(handle.uuid)
        }
        throw IllegalStateException("Can't create link from ${layoutNode.view} for $valueType")
    }

}

class RemoteValueProvider<T: Any>(
    val id: UUID,
) : ValueProvider<T>, Attachable<T> {

    companion object {

        /**
         * Wire codec: uuid only. The value's [net.minecraft.network.codec.StreamCodec] is not sent;
         * the client associates it with the uuid when the owning modifier attaches.
         */
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RemoteValueProvider<*>> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, { it.id },
        ) { id ->
            RemoteValueProvider<Any>(id)
        }

    }

    private var view: View? = null

    override val value: T?
        get() {
            // The receiver decodes the value lazily with the codec registered for this uuid.
            return (view as? ValueSyncReceiver)?.getValue(id)
        }

    override fun attach(node: LayoutNode) {
        view = node.view
    }

    override fun detach() {
        view = null
    }

}