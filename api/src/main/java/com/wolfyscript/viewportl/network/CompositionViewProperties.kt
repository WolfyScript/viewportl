package com.wolfyscript.viewportl.network

import net.fabricmc.fabric.api.serialization.v1.MoreCodecs
import net.fabricmc.fabric.impl.serialization.SpecialCodecs
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.serializer.ComponentEncoder
import net.minecraft.client.gui.components.ChatComponent
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.util.ExtraCodecs

/**
 * S2C: Carries the current [ViewProperties][com.wolfyscript.viewportl.ui.ViewProperties]
 * of the runtime's view to the client, so it can size and title the rendered screen.
 *
 * Sent when a synced composition is activated and whenever the view's properties change.
 *
 * @param runtimeId the id of the [UIRuntime][com.wolfyscript.viewportl.runtime.UIRuntime] the view belongs to
 * @param width the view's width in layout units
 * @param height the view's height in layout units
 * @param title the view's title (plain text), or `null` when untitled
 */
class CompositionViewProperties(
    val runtimeId: Long,
    val width: Float,
    val height: Float,
    val title: Component = Component.empty(),
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionViewProperties> =
            createViewportlCustomPacketPayloadType("view_properties")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionViewProperties> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionViewProperties::runtimeId,
            ByteBufCodecs.FLOAT, CompositionViewProperties::width,
            ByteBufCodecs.FLOAT, CompositionViewProperties::height,
            ComponentSerialization.STREAM_CODEC, { it.title }
        ){ runtimeId, width, height, title ->
            CompositionViewProperties(runtimeId, width, height, title)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionViewProperties> = TYPE

}
