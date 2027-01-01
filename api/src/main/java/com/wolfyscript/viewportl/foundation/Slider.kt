package com.wolfyscript.viewportl.foundation

import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.ui.SourceValueProvider
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.*

/**
 * A track sprite with a draggable handle.
 *
 * @param modifier the modifier stack builder applied to the slider (size, …); the slider modifier
 *        is applied last so the track and handle draw over any background passed here
 * @param value the starting slider value, coerced to 0..1
 * @param onValueChange invoked with the new value whenever it changes (server-side), mirroring MC's
 *        `AbstractSliderButton.applyValue`
 */
@Composable
fun Slider(
    modifier: ModifierStackBuilder = Modifier,
    value: () -> Float,
    onValueChange: (Float) -> Unit = {},
) {
    val stack = Modifier
        .defaultMinSize(minHeight = SliderDefaults.DefaultHeight)
        .apply {
            for (typed in modifier.data) {
                push(typed)
            }
        }
        .apply {
            push(
                ModifierTypes.slider.resolveOrThrow().createTypedModifier(
                    SliderModifierDataImpl(
                        value = SyncSlot.local(ValueTypes.FLOAT, SourceValueProvider(value)),
                        onValueChange = { value -> onValueChange(value) },
                    )
                )
            )
        }

    Layout(
        stack,
        content = {},
        MeasurePolicies.boxEmpty.resolveOrThrow()
            .createTypedMeasurePolicy(EmptyBoxMeasurePolicy),
    )
}

/**
 * Defaults of the [Slider].
 */
object SliderDefaults {

    /** The height of a slider in layout units. */
    val DefaultHeight: Dp = 20.dp

    /** The width of the slider handle in layout units. */
    val HandleWidth: Dp = 8.dp

    /** Half the handle width, used to map the mouse position to the value. */
    val HandleHalfWidth: Dp = 4.dp

}