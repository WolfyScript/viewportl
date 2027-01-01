package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.fillMaxWidth

/**
 * A layout scaffold: a fixed [header] at the top, a fixed [footer] at the bottom, and [content] filling the space between them.
 *
 * The content area is given the remaining vertical space (via [ColumnScope.weight]), so it can
 * fill, scroll, or host any layout. This is the generic form of the fixed-header/footer pattern
 * used by the Minecraft screens and by [SelectionList].
 *
 * @param modifier the modifier stack builder applied to the scaffold's [Column]
 * @param header optional content fixed at the top (full width)
 * @param footer optional content fixed at the bottom (full width)
 * @param content the composable filling the space between header and footer
 */
@Composable
fun Scaffold(
    modifier: ModifierStackBuilder = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier) {
        header?.invoke()
        // The content fills the space between header and footer; the weighted box gives it the
        // bounded viewport it lays out (or scrolls) against.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
        footer?.invoke()
    }
}