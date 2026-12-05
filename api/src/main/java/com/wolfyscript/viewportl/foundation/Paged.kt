package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.wrappers.minecraft.snapshot
import com.wolfyscript.viewportl.ui.layout.Arrangement
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.fillMaxWidth
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/**
 * Creates a paged layout that displays content with previous and next page navigation controls.
 *
 * The layout consists of a page content area that occupies the remaining vertical space
 * and a navigation bar at the bottom containing a previous button, optional control content,
 * and a next button. The current page index is managed internally and the [onPageChange]
 * callback is invoked whenever the user navigates to a different page.
 *
 * @param modifier A [ModifierStackBuilder] callback used to build the modifier stack applied
 *        to the root column layout node.
 * @param totalPages The total number of pages available. Must be at least 1.
 * @param onPageChange Callback invoked with the new page index (zero-based) whenever the
 *        user navigates to a different page via the previous or next button.
 * @param controlContent Optional composable content displayed between the previous and next
 *        navigation buttons, such as a page indicator. If `null`, the navigation buttons
 *        are spaced apart with no center content.
 * @param pageContent The composable lambda that produces the content for the current page.
 *        This content is placed in a box that fills the remaining vertical space above
 *        the navigation bar.
 */
@Composable
fun Paged(
    modifier: ModifierStackBuilder,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    controlContent: (@Composable () -> Unit)? = null,
    pageContent: @Composable () -> Unit,
) {
    var pageIndex: Int by remember { mutableStateOf(0) }

    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            pageContent()
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button(onClick = {
                if (pageIndex > 0) {
                    pageIndex--
                    onPageChange(pageIndex)
                }
            }) {
                ItemDisplay(stack = { PagedDefaults.IconPreviousPage })
            }
            if (controlContent != null) {
                Row(Modifier.weight(1f, false)) {
                    controlContent()
                }
            }
            Button(onClick = {
                if (pageIndex < totalPages - 1) {
                    pageIndex++
                    onPageChange(pageIndex)
                }
            }) {
                ItemDisplay(stack = { PagedDefaults.IconNextPage })
            }
        }
    }
}

object PagedDefaults {

    val IconNextPage = ItemStack(Items.CONCRETE.green).apply {
        set(DataComponents.ITEM_NAME, "Next Page".deser().vanilla())
    }.snapshot()

    val IconPreviousPage = ItemStack(Items.CONCRETE.red).apply {
        set(DataComponents.ITEM_NAME, "Previous Page".deser().vanilla())
    }.snapshot()

}