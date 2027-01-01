package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.scafall.registry.referenced
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.foundation.layout.IntrinsicHeightModifier
import com.wolfyscript.viewportl.foundation.layout.IntrinsicWidthModifier
import com.wolfyscript.viewportl.foundation.layout.IntrinsicsHeightModifierNode
import com.wolfyscript.viewportl.foundation.layout.IntrinsicsWidthModifierNode
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.identifier.viewportl

/**
 * Registry of all available modifier types in the Viewportl layout system.
 *
 * Each property holds a [ValueReference] to a specific [ModifierType] resolved
 * from the Viewportl modifier registry. These references are used to look up
 * concrete [ModifierType] implementations by their registry key when registering
 * modifier types and encoding or decoding [ModifierData] values.
 */
object ModifierTypes {

    // interaction, custom lambda
    val clickable = create<ClickableModifierData, ClickableModifierNodeImpl>("clickable")
    val inventoryDraw = create<InventoryDrawModifierData<InventoryDrawModifierNode>, InventoryDrawModifierNode>("inventory_draw")
    val layout = create<LayoutModifierData, LayoutModifierNode>("layout")
    val slot = create<SlotInputModifier, SlotInputModifierNode>("slot")
    val scrollSelect = create<ScrollSelectableModifier, ScrollSelectableModifierNode>("scroll_select")
    val scroll = create<ScrollModifier, ScrollModifierNode>("scroll")
    val textInput = create<TextInputModifier, TextInputModifierNode>("text_input")
    val textFieldContent = create<TextFieldContentModifier, TextFieldContentModifierNode>("text_field_content")
    val slider = create<SliderModifier, SliderModifierNode>("slider")
    val playerFace = create<PlayerFaceModifier, PlayerFaceModifierNode>("player_face")

    // values only
    val size = create<SizeModifier, SizeModifierNode>("size")
    val defaultMinSize = create<DefaultMinSizeModifier, DefaultMinSizeModifierNode>("default_min_size")
    val intrinsicWidth = create<IntrinsicWidthModifier, IntrinsicsWidthModifierNode>("intrinsic_width")
    val intrinsicHeight = create<IntrinsicHeightModifier, IntrinsicsHeightModifierNode>("intrinsic_height")
    val fill = create<FillModifierData, FillModifierNode>("fill")
    val padding = create<PaddingModifier, PaddingModifierNode>("padding")
    val layoutWeight = create<LayoutWeightModifier, LayoutWeightNode>("layout_weight")
    val texture = create<TextureModifier, TextureModifierNode>("texture")
    val background = create<BackgroundModifier, BackgroundModifierNode>("background")
    val itemDisplay = create<ItemDisplayModifier, ItemDisplayModifierNode>("item_display")
    val text = create<TextModifier, TextModifierNode>("text")
    val tooltip = create<TooltipModifier, TooltipModifierNode>("tooltip")

    private inline fun <reified D: ModifierData<N>, reified N: ModifierNode> create(key: String): ValueReference<ModifierType<*, *>, ModifierType<D, N>> {
        return ViewportlRegistryTypes.modifiers.key.referenced<ModifierType<*,*>, ModifierType<D, N>>(Key.viewportl(key)).reference { Viewportl.get().registries }
    }

}
