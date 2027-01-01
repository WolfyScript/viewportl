package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.viewportl.ui.layout.Alignment
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import kotlinx.coroutines.delay
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import kotlin.time.Duration.Companion.milliseconds

/**
 * An animated loading indicator: a [message] above a row of dots that cycles through the Minecraft frames
 * (`O o o`, `o O o`, `o o O`, `o O o`) every [LoadingIndicatorDefaults.FrameIntervalMillis] milliseconds.
 *
 * The dot frame is driven by a coroutine that advances a frame counter on a fixed delay.
 * The counter is read during composition, so each advance recomposes the indicator and syncs the new frame to clients.
 * The message is rendered in the default text color, the dots in [LoadingIndicatorDefaults.DotsColor].
 *
 * @param modifier the modifier stack builder applied to the column holding the message and dots
 * @param message the text shown above the dots
 */
@Composable
fun LoadingIndicator(
    modifier: ModifierStackBuilder = Modifier,
    message: Component = Component.empty(),
) {
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(LoadingIndicatorDefaults.FrameIntervalMillis.milliseconds)
            frame = (frame + 1) % LoadingIndicatorDefaults.Dots.size
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value = { message })
        Text(value = { LoadingIndicatorDefaults.Dots[frame].deser().color(TextColor.color(LoadingIndicatorDefaults.DotsColor)) })
    }
}

/**
 * Defaults of the [LoadingIndicator] constants.
 */
object LoadingIndicatorDefaults {

    /** The dot frames Minecraft cycles through (`LoadingDotsText.FRAMES`). */
    val Dots: List<String> = listOf("O o o", "o O o", "o o O", "o O o")

    /** The interval between dot frames in milliseconds. */
    const val FrameIntervalMillis: Long = 300L

    /** The ARGB color of the dots (Minecraft's `-8355712` = `0xFF7F7F80`). */
    const val DotsColor: Int = 0x7F7F80

}