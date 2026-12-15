package com.wolfyscript.viewportl

import com.wolfyscript.scafall.Scafall
import com.wolfyscript.scafall.identifier.Key

const val VIEWPORTL_NAMESPACE = "viewportl"

val Scafall.viewportl: Viewportl
    get() {
        return Viewportl.get()
    }

fun Key.Companion.viewportl(value: String): Key = Key.key(VIEWPORTL_NAMESPACE, value)
