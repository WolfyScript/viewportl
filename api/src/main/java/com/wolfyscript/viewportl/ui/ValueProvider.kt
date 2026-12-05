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
            return RemoteValueProvider(handle.uuid, valueType)
        }
        throw IllegalStateException("Can't create link from ${layoutNode.view} for $valueType")
    }

}

class RemoteValueProvider<T: Any>(
    val id: UUID,
    val valueType: ValueType<T>
) : ValueProvider<T>, Attachable<T> {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RemoteValueProvider<*>> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, { it.id },
            ValueType.STREAM_CODEC, { it.valueType }
        ) { id, type ->
            RemoteValueProvider(id, type)
        }

    }

    private var view: View? = null

    override val value: T? = null
        get() {
            if (field != null) {
                return field
            }
            if (view?.phase != ValuePhase.NONE) {
                val receiver = view
                if (receiver is ValueSyncReceiver) {
                    return receiver.getValue(id, valueType)
                }
            }
            return null
        }

    override fun attach(node: LayoutNode) {
        view = node.view
    }

    override fun detach() {
        view = null
    }

}