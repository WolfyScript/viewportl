package com.wolfyscript.viewportl.ui.layout

interface Measurable : IntrinsicMeasurable {

    /**
     * Measures this measurable, determining its dimensions based on the incoming [constraints].
     *
     * @return The dimensions of the measurable that can be used to place it in the next step.
     */
    fun measure(constraints: Constraints) : Placeable

}