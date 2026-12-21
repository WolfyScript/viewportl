package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.SyncSlot
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.item.ItemStack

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
 * @param cursorSlot the uuid of the carried (cursor) value slot
 */
class CompositionViewProperties(
    val runtimeId: Long,
    val width: Float,
    val height: Float,
    val title: Component = Component.empty(),
    val cursorSlot: SyncSlot<ItemStack>,
) : CustomPacketPayload {

    companion object {

        val TYPE: CustomPacketPayload.Type<CompositionViewProperties> =
            createViewportlCustomPacketPayloadType("view_properties")

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, CompositionViewProperties> = StreamCodec.composite(
            ByteBufCodecs.LONG, CompositionViewProperties::runtimeId,
            ByteBufCodecs.FLOAT, CompositionViewProperties::width,
            ByteBufCodecs.FLOAT, CompositionViewProperties::height,
            ComponentSerialization.STREAM_CODEC, { it.title },
            SyncSlot.codec(ValueType(ItemStack.OPTIONAL_STREAM_CODEC, ItemStack::class.java)), CompositionViewProperties::cursorSlot,
        ){ runtimeId, width, height, title, cursorSlot ->
            CompositionViewProperties(runtimeId, width, height, title, cursorSlot)
        }

    }

    override fun type(): CustomPacketPayload.Type<CompositionViewProperties> = TYPE

}
