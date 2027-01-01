package com.wolfyscript.viewportl.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec

interface CompositionInstruction {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionInstruction> = StreamCodec.of(
            { output, value ->
                output.writeById({ it.compositionType.ordinal }, value)

                when (value) {
                    is CompositionNewNode -> CompositionNewNode.STREAM_CODEC.encode(output, value)
                    is CompositionInsertNode -> CompositionInsertNode.STREAM_CODEC.encode(output, value)
                    is CompositionMoveNodes -> CompositionMoveNodes.STREAM_CODEC.encode(output, value)
                    is CompositionRemoveNodes -> CompositionRemoveNodes.STREAM_CODEC.encode(output, value)
                    else -> throw IllegalStateException("Unsupported composition type: ${value.javaClass.canonicalName}")
                }

            },
            { input ->
                val type = input.readById { Type.entries[it] }

                when (type) {
                    Type.NEW -> CompositionNewNode.STREAM_CODEC.decode(input)
                    Type.INSERT -> CompositionInsertNode.STREAM_CODEC.decode(input)
                    Type.MOVE -> CompositionMoveNodes.STREAM_CODEC.decode(input)
                    Type.REMOVE -> CompositionRemoveNodes.STREAM_CODEC.decode(input)
                    else -> throw IllegalStateException("Unsupported composition type: ${type.javaClass.canonicalName}")
                }
            }
        )

    }

    val compositionType: Type

    enum class Type {

        NEW, INSERT, MOVE, REMOVE

    }

}