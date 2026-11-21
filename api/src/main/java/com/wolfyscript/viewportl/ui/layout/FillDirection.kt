package com.wolfyscript.viewportl.ui.layout

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

enum class FillDirection  {

    Vertical,
    Horizontal,
    Both;

    val isVertical: Boolean
        get() = this == Vertical || this == Both

    val isHorizontal: Boolean
        get() = this == Horizontal || this == Both

    companion object {
        val STREAM_CODEC: StreamCodec<ByteBuf, FillDirection> = ByteBufCodecs.idMapper(
            { entries[it] },
            FillDirection::ordinal
        )
    }

}