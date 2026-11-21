package com.wolfyscript.viewportl.ui.layout

import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec

object Alignment {

    // Vertical Alignments
    val Top: Vertical = VerticalImpl(-1)
    val CenterVertically: Vertical = VerticalImpl(0)
    val Bottom: Vertical = VerticalImpl(1)

    // Horizontal Alignments
    val Start: Horizontal = HorizontalImpl(-1)
    val CenterHorizontally: Horizontal = HorizontalImpl(0)
    val End: Horizontal = HorizontalImpl(1)

    // Combined 2D Alignments
    val TopStart: HorizontalAndVertical = Top + Start
    val TopCenter: HorizontalAndVertical = Top + CenterHorizontally
    val TopEnd: HorizontalAndVertical = Top + End

    val CenterStart: HorizontalAndVertical = CenterVertically + Start
    val Center: HorizontalAndVertical = CenterVertically + CenterHorizontally
    val CenterEnd: HorizontalAndVertical = CenterVertically + End

    val BottomStart: HorizontalAndVertical = Bottom + Start
    val BottomCenter: HorizontalAndVertical = Bottom + CenterHorizontally
    val BottomEnd: HorizontalAndVertical = Bottom + End

    /**
     * Calculates the position of an item of a certain width within an available width.
     * The [LayoutDirection] may be used to mirror the alignment.
     */
    fun interface Horizontal {

        fun align(size: Dp, space: Dp, layoutDirection: LayoutDirection): Dp

        operator fun plus(vertical: Vertical): HorizontalAndVertical = HorizontalAndVerticalImpl(this, vertical)

        companion object {

            val STREAM_CODEC: StreamCodec<ByteBuf, Horizontal> = ByteBufCodecs.idMapper(
                {
                    when (it) {
                        0 -> Start
                        1 -> CenterHorizontally
                        2 -> End
                        else -> throw IllegalArgumentException("Unknown horizontal alignment id: $it")
                    }
                },
                {
                    when (it) {
                        Start -> 0
                        CenterHorizontally -> 1
                        End -> 2
                        else -> throw IllegalArgumentException("Unknown horizontal alignment: $it")
                    }
                }
            )

        }

    }

    /**
     * Calculates the position of an item of a certain height within an available height.
     */
    fun interface Vertical {

        fun align(size: Dp, space: Dp): Dp

        operator fun plus(horizontal: Horizontal): HorizontalAndVertical = HorizontalAndVerticalImpl(horizontal, this)

        companion object {

            val STREAM_CODEC: StreamCodec<ByteBuf, Vertical> = ByteBufCodecs.idMapper(
                {
                    when (it) {
                        0 -> Top
                        1 -> CenterVertically
                        2 -> Bottom
                        else -> throw IllegalArgumentException("Unknown vertical alignment id: $it")
                    }
                },
                {
                    when (it) {
                        Top -> 0
                        CenterVertically -> 1
                        Bottom -> 2
                        else -> throw IllegalArgumentException("Unknown vertical alignment: $it")
                    }
                }
            )

        }

    }

    /**
     * Calculates the position of an item area within a container area.
     */
    fun interface HorizontalAndVertical {

        fun align(size: Offset, space: Offset, layoutDirection: LayoutDirection): Offset

        companion object {

            val STREAM_CODEC: StreamCodec<ByteBuf, HorizontalAndVertical> = StreamCodec.of(
                { output, value ->
                    val impl = value as? HorizontalAndVerticalImpl
                        ?: throw IllegalArgumentException("Unknown horizontal and vertical alignment: $value")
                    Horizontal.STREAM_CODEC.encode(output, impl.horizontal)
                    Vertical.STREAM_CODEC.encode(output, impl.vertical)
                },
                { input ->
                    Horizontal.STREAM_CODEC.decode(input) + Vertical.STREAM_CODEC.decode(input)
                }
            )

        }

    }

    private class HorizontalImpl(val bias: Int) : Horizontal {

        override fun align(
            size: Dp,
            space: Dp,
            layoutDirection: LayoutDirection,
        ): Dp {
            val center = (space - size) / 2
            val resolvedBias = if (layoutDirection == LayoutDirection.LtR) bias else -1 * bias
            return center * (1 + resolvedBias)
        }

    }

    private class VerticalImpl(val bias: Int) : Vertical {

        override fun align(
            size: Dp,
            space: Dp,
        ): Dp {
            val center = (space - size) / 2
            return center * (1 + bias)
        }

    }

    private class HorizontalAndVerticalImpl(val horizontal: Horizontal, val vertical: Vertical) : HorizontalAndVertical {

        override fun align(
            size: Offset,
            space: Offset,
            layoutDirection: LayoutDirection,
        ): Offset {
            return Offset(
                horizontal.align(size.x, space.x, layoutDirection),
                vertical.align(size.y, space.y)
            )
        }

    }

}