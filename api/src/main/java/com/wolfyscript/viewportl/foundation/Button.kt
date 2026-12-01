/*
 *     viewportl - multiplatform GUI framework to easily create reactive GUIs
 *     Copyright (C) 2024  WolfyScript
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.clickable
import com.wolfyscript.viewportl.ui.modifier.defaultMinSize
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.texture

/**
 * Creates a clickable button composed of a horizontal row layout with default minimum
 * dimensions defined by [ButtonDefaults.MinWidth] and [ButtonDefaults.MinHeight].
 *
 * The button renders its [content] within a row scope, allowing children to participate
 * in horizontal space distribution via [RowScope.weight]. The entire button area is
 * responsive to click events, triggering the [onClick] callback upon interaction.
 *
 * @param modifier The modifier stack builder applied to the button's row layout node,
 *        allowing customization of layout, positioning, and behavior.
 * @param onClick The callback invoked when the button is clicked.
 * @param content The composable lambda that produces the children rendered inside the
 *        button, executed within a [RowScope] to provide row-specific layout modifiers.
 */
@Composable
fun Button(modifier: ModifierStackBuilder = Modifier, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .texture(Key.minecraft("widget/button"), Key.minecraft("widget/button_highlighted"))
            .defaultMinSize(
                ButtonDefaults.MinWidth,
                ButtonDefaults.MinHeight
            )
            .clickable { onClick() },
        content = content
    )
}

object ButtonDefaults {

    val MinWidth: Dp = 24.dp
    val MinHeight: Dp = 24.dp

}