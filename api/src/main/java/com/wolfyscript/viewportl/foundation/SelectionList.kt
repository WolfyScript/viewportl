package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.modifier.*

/**
 * A scrollable, selectable list.
 *
 * The [header] and [footer] stay fixed while the rows scroll (they sit outside the [ScrollArea]).
 *
 * Keyboard navigation (arrow keys / enter) is not implemented yet, rows are selected by clicking.
 *
 * @param modifier the modifier stack builder applied to the whole list (size, background, …)
 * @param items the list of items; read during composition, so a reactive source re-renders the list
 * @param selected the currently selected item (hoisted state), or `null` for none
 * @param onSelect invoked with the clicked item (server-side, via the row's clickable modifier)
 * @param entryHeight the height of each row in layout units
 * @param selectionColor the ARGB color of the selected row's highlight fill
 * @param header optional content fixed above the scrolling rows
 * @param footer optional content fixed below the scrolling rows
 * @param itemContent renders a single row; receives the item and whether it is selected
 */
@Composable
fun <T> SelectionList(
    modifier: ModifierStackBuilder = Modifier,
    items: () -> List<T>,
    selected: () -> T? = { null },
    onSelect: (T) -> Unit = {},
    entryHeight: Dp = SelectionListDefaults.EntryHeight,
    selectionColor: Int = SelectionListDefaults.SelectionColor,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    itemContent: @Composable (item: T, isSelected: () -> Boolean) -> Unit,
) {
    Column(modifier) {
        header?.invoke()

        // The scroll area fills the space between header and footer; wrapping it in a weighted box
        // gives it the bounded viewport it scrolls against (see ScrollArea).
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ScrollArea(Modifier.padding(end = 6.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    val list = items()
                    for (item in list) {
                        key(item) {
                            // Using lambdas to divert the actual value access to the draw phase
                            // This prevents it from recomposing on every selection
                            val isSelected = { item == selected() }
                            val rowModifier = Modifier
                                .fillMaxWidth()
                                .height(entryHeight)
                                .clickable { onSelect(item) }
                                .background {
                                    if (isSelected()) {
                                        selectionColor
                                    } else {
                                        0x00000000.toInt()
                                    }
                                }
                            Box(rowModifier) {
                                itemContent(item, isSelected)
                            }
                        }
                    }
                }
            }
        }

        footer?.invoke()
    }
}

/**
 * Defaults of the [SelectionList].
 */
object SelectionListDefaults {

    /** The default height of a list row in layout units. */
    val EntryHeight: Dp = 20.dp

    /**
     * The ARGB color of the selected row's highlight fill. Mirrors the Minecraft
     * `AbstractSelectionList` selection outline color (opaque gray).
     */
    val SelectionColor: Int = 0xFF808080.toInt()

}