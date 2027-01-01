package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.ui.modifier.Modifier
import com.wolfyscript.viewportl.ui.modifier.ModifierStackBuilder
import com.wolfyscript.viewportl.ui.modifier.background
import com.wolfyscript.viewportl.ui.modifier.fillMaxHeight
import com.wolfyscript.viewportl.ui.modifier.fillMaxWidth

/**
 * A progress bar that fills a track to the given [fraction] (0..1), drawn with two solid-color
 * fills: the [track][ProgressBarDefaults.TrackColor] behind the whole bar and the [fillColor] for
 * the progressed part.
 *
 * @param modifier the modifier stack builder applied to the track (must provide horizontal sizing)
 * @param fraction the progressed fraction, coerced to 0..1
 * @param fillColor the ARGB color of the progressed part
 */
@Composable
fun ProgressBar(
    modifier: ModifierStackBuilder = Modifier,
    fraction: () -> Float,
    fillColor: Int = ProgressBarDefaults.FillColor,
) {
    Box(modifier.background(ProgressBarDefaults.TrackColor)) {
        Box(
            Modifier
                .fillMaxWidth(fraction().coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(fillColor)
        )
    }
}

/**
 * Defaults of the [ProgressBar].
 */
object ProgressBarDefaults {

    /** The ARGB color of the track behind the whole bar (a dark, recessed gray). */
    val TrackColor: Int = 0xFF1E1E1E.toInt()

    /** The ARGB color of the progressed part (a green fill). */
    val FillColor: Int = 0xFF3FBF3F.toInt()

}