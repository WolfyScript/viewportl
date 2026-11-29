package com.wolfyscript.viewportl.gui.factories

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.runtime.UIRuntime
import kotlin.coroutines.CoroutineContext

interface ClientUIFactory {

    fun createRemoteSyncedRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
    ): UIRuntime

    fun createLocalRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
    )

}