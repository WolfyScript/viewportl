package com.wolfyscript.viewportl.ui

import com.wolfyscript.viewportl.network.FetchValue
import io.netty.buffer.ByteBuf
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

enum class ValuePhase {

    LAYOUT, RENDER;

    companion object {
        val STREAM_CODEC: StreamCodec<ByteBuf, ValuePhase> = ByteBufCodecs.idMapper(
            { ValuePhase.entries[it] },
            ValuePhase::ordinal
        )
    }
}

interface ValueProvider<T: Any> {

    val value: T?

    fun attach(node: LayoutNode) : AttachedValueProvider<T>

}

interface Linkable<T: Any> {

    fun createLink(layoutNode: LayoutNode, codec: StreamCodec<RegistryFriendlyByteBuf, T>) : RemoteValueProvider<T>

}

interface AttachedValueProvider<T: Any> : ValueProvider<T> {

    val id: Int
    val nodeId: Long

    fun detach()

}

class SourceValueProvider<T: Any>(
    val supplier: () -> T
) : AttachedValueProvider<T>, Linkable<T> {

    override var id: Int = 0
    override var nodeId: Long = 0

    override val value: T
        get() = supplier()

    override fun attach(node: LayoutNode): AttachedValueProvider<T> {
        TODO()
    }

    override fun createLink(layoutNode: LayoutNode, codec: StreamCodec<RegistryFriendlyByteBuf, T>): RemoteValueProvider<T> {
        val handle = layoutNode.createLink(this, codec)
        return RemoteValueProvider(handle.uuid)
    }

    override fun detach() {
        TODO("Not yet implemented")
    }

}

class RemoteValueProvider<T: Any>(
    val id: UUID
) : ValueProvider<T> {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, RemoteValueProvider<*>> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, { it.id }
        ) { id ->
            RemoteValueProvider<Any>(id)
        }

    }

    override val value: T? = null
        get() {
            if (field != null) {
                return field
            }
            ClientPlayNetworking.send(FetchValue(id, ValuePhase.LAYOUT))

            // TODO: Receive value from server
            return null
        }

    override fun attach(node: LayoutNode): AttachedValueProvider<T> {
        TODO("Not yet implemented")
    }

}