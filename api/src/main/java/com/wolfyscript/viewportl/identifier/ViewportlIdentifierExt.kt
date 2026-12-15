package com.wolfyscript.viewportl.identifier

import com.wolfyscript.scafall.identifier.Key

const val VIEWPORTL_NAMESPACE = "viewportl"

fun Key.Companion.viewportl(value: String): Key = Key.key(VIEWPORTL_NAMESPACE, value)
