package com.wolfyscript.viewportl.ui

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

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

class SourceValueProvider<T: Any>(
    val supplier: () -> T
) : ValueProvider<T> {

    override val value: T
        get() = supplier()

}
