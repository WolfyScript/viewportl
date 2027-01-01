package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.clickable
import com.wolfyscript.viewportl.ui.modifier.defaultMinSize
import com.wolfyscript.viewportl.ui.modifier.texture
import net.kyori.adventure.text.Component

/**
 * A tab bar: a row of clickable tabs, one selected.
 * // TODO: fix text alignment
 *
 * @param modifier the modifier stack builder applied to the whole tab bar row
 * @param tabs the list of tabs; read during composition, so a reactive source re-renders the bar
 * @param selected the currently selected tab (hoisted state)
 * @param onSelect invoked with the clicked tab
 * @param tabLabel renders a tab's label
 */
@Composable
fun <T> TabBar(
    modifier: ModifierStackBuilder = Modifier,
    tabs: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    tabLabel: (T) -> Component,
) {
    Row(modifier) {
        for (tab in tabs) {
            TabItem(tab, tab == selected, onSelect, tabLabel)
        }
    }
}

/**
 * A single tab: a button-like row with the tab sprite selected from the (selected, hovered) state
 * and the tab's [tabLabel]. Built directly (not via [Button]) because [Button] hardcodes the
 * generic button texture.
 */
@Composable
private fun <T> TabItem(
    tab: T,
    isSelected: Boolean,
    onSelect: (T) -> Unit,
    tabLabel: (T) -> Component,
) {
    val normal = if (isSelected) Key.minecraft("widget/tab_selected") else Key.minecraft("widget/tab")
    val highlighted =
        if (isSelected) Key.minecraft("widget/tab_selected_highlighted") else Key.minecraft("widget/tab_highlighted")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .texture(normal, highlighted)
            .defaultMinSize(TabBarDefaults.MinWidth, TabBarDefaults.MinHeight)
            .clickable { onSelect(tab) },
    ) {
        Text(value = { tabLabel(tab) })
    }
}

/**
 * Defaults of the [TabBar].
 */
object TabBarDefaults {

    /** The minimum width of a tab in layout units. */
    val MinWidth: Dp = 40.dp

    /** The minimum height of a tab in layout units. */
    val MinHeight: Dp = 20.dp

}