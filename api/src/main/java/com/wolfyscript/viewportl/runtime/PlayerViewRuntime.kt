package com.wolfyscript.viewportl.runtime

import kotlin.coroutines.CoroutineContext

interface PlayerViewRuntime {

    var activeRuntime: CompositionRuntime?

    fun getOwn(coroutineContext: CoroutineContext): CompositionRuntime

}