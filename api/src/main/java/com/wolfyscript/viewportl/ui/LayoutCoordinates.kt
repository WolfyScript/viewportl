package com.wolfyscript.viewportl.ui

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset

class LayoutCoordinates(
    parent: LayoutCoordinates? = null,
    width: Dp,
    height: Dp,
    position: Offset = Offset.Zero
) {

    /**
     * The parent coordinate system or null if not attached or if it is the root coordinate system
     */
    var parent: LayoutCoordinates? = parent
        internal set

    var width: Dp = width
        internal set

    var height: Dp = height
        internal set

    /**
     * The position of this coordinate system in the parent coordinate system
     */
    var position: Offset = position
        internal set

    fun localTo(coordinates: LayoutCoordinates, position: Offset): Offset {
        if (coordinates == this) {
            return position
        }
        var accumulated = position
        var current: LayoutCoordinates? = this
        while (current != null) {
            if (current == coordinates) { return accumulated }
            accumulated = current.toParentPosition(accumulated)
            current = current.parent
        }
        return accumulated
    }

    fun toParentPosition(
        position: Offset
    ): Offset {
        return position + this.position
    }

    fun fromParentPosition(
        position: Offset
    ): Offset {
        return position - this.position
    }

    override fun toString(): String {
        var currentParent = parent
        var count = 0
        while (currentParent != null) {
            currentParent = currentParent.parent
            count++
        }
        return buildString {
            append("${width}x${height} at (${position.x}, ${position.y})")
            if (count > 0) {
                if (count > 1) {
                    append(" ...${count - 1}... in ")
                } else {
                    append(" in ")
                }
                append(currentParent.toString())
            }
        }
    }

}