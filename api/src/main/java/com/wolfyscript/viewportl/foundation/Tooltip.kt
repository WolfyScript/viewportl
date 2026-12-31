package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.TooltipModifier
import com.wolfyscript.viewportl.ui.modifier.tooltip

/**
 * Wraps [content] so that it shows [tooltipText] as a tooltip while hovered, replacing the
 * Minecraft `Tooltip`/`WidgetTooltipHolder` widgets.
 *
 * The tooltip content is a synced value (server-authoritative) and is shown by the client's hover
 * tooltip pass (first-call-wins, so the topmost hovered widget wins). The content is read during
 * composition, so a reactive source updates the tooltip.
 *
 * The wrapped [content] is placed in a [Box] that sizes to it; the tooltip is anchored to the
 * hovered area (the mouse position).
 *
 * @param modifier the modifier stack builder applied to the wrapping box
 * @param tooltipText the tooltip content, read during composition (reactive sources update it)
 * @param content the composable to wrap (the widget that shows the tooltip on hover)
 */
@Composable
fun Tooltip(
    modifier: ModifierStackBuilder = Modifier,
    tooltipText: () -> net.kyori.adventure.text.Component,
    content: @Composable () -> Unit,
) {
    // The tooltip content is kept current across recompositions without recreating the remembered
    // slot (which would change the sync uuid): the slot reads it through this state. Remembering the
    // slot keeps the sync uuid stable (see TextField for the same pattern).
    val currentTooltipText = rememberUpdatedState(tooltipText)
    val slot = remember {
        SyncSlot.local(TooltipModifier.VALUE_TYPE, SourceValueProvider { currentTooltipText.value().vanilla() })
    }
    Box(modifier.tooltip(slot)) {
        content()
    }
}