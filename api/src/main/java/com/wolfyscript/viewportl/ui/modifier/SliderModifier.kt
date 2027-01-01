package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.foundation.SliderDefaults
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Applies the [slider][SliderModifier] modifier with the given [data] to the stack, turning the
 * associated node into a draggable slider.
 *
 * See [SliderModifier] for details and the [Slider][com.wolfyscript.viewportl.foundation.Slider]
 * composable for the usual way to apply it.
 */
fun ModifierStackBuilder.slider(data: SliderModifier): ModifierStackBuilder {
    return push(ModifierTypes.slider.resolveOrThrow().createTypedModifier(data))
}

/**
 * A synced slider modifier that turns a layout node into a drag-controlled slider.
 */
interface SliderModifier : ModifierData<SliderModifierNode>, SyncedModifierData<SliderModifierNode>, CustomPacketPayload {

    /**
     * TODO: separate client-side value with sync to server
     */
    val value: SyncSlot<Float>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/slider").toMc()
        val TYPE: CustomPacketPayload.Type<SliderModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SliderModifier> = StreamCodec.composite(
            SyncSlot.codec(ValueTypes.FLOAT), { it.value },
        ) { value ->
            SliderModifierDataImpl(value, { })
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface SliderModifierNode : ModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key
        get() = ClientDrawerKeys.slider

    val view: View

    var value: ValueProvider<Float>

    fun dragTo(localX: Float, width: Float)

}

class SliderModifierDataImpl(
    override val value: SyncSlot<Float>,
    internal val onValueChange: (Float) -> Unit,
) : SliderModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(value)

    override fun create(layoutNode: LayoutNode): SliderModifierNode {
        return SliderModifierNodeImpl(
            value = value.resolveProvider(layoutNode.view),
            onValueChange = onValueChange,
        )
    }

    override fun update(node: SliderModifierNode) {
        node.value = value.resolveProvider(node.view)
        if (node is SliderModifierNodeImpl) {
            node.onValueChange = onValueChange
        }
    }

}

class SliderModifierNodeImpl(
    override var value: ValueProvider<Float>,
    internal var onValueChange: ((Float) -> Unit)?,
) : LifecycleAwareModifierNode(), SliderModifierNode {

    override fun onAttach() {}

    override fun onDetach() {}

    override fun dragTo(localX: Float, width: Float) {
        val state = value.value ?: return
        val handleWidth = SliderDefaults.HandleWidth.value
        val range = width - handleWidth
        if (range <= 0f) return
        val newValue = ((localX - SliderDefaults.HandleHalfWidth.value) / range).coerceIn(0f, 1f)
        if (newValue == state) return
        onValueChange?.invoke(newValue)
    }

}

internal fun Registry<ModifierType<*, *>>.registerSliderModifier() {
    register(
        ModifierTypes.slider.key.key,
        createModifierType(SliderModifier::class.java, SliderModifierNode::class.java, SliderModifier.STREAM_CODEC)
    )
}