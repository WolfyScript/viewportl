package com.wolfyscript.viewportl.ui

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

enum class IntrinsicSize {

    Min,
    Max;

    companion object {
        val STREAM_CODEC: StreamCodec<ByteBuf, IntrinsicSize> = ByteBufCodecs.idMapper(
            { IntrinsicSize.entries[it] },
            IntrinsicSize::ordinal
        )
    }

}

enum class IntrinsicDimension {
    Width,
    Height;

    companion object {
        val STREAM_CODEC: StreamCodec<ByteBuf, IntrinsicDimension> = ByteBufCodecs.idMapper(
            { IntrinsicDimension.entries[it] },
            IntrinsicDimension::ordinal
        )
    }

}