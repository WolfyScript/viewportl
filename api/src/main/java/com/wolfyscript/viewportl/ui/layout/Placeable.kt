package com.wolfyscript.viewportl.ui.layout

interface Placeable {

    /**
     * The outer width of this placeable visible to the parent
     */
    val width: Dp

    /**
     * The outer height of this placeable visible to the parent
     */
    val height: Dp

    /**
     * Places this placeable into the parent coordinate system.
     */
    fun placeNoOffset(x: Dp, y: Dp)

}