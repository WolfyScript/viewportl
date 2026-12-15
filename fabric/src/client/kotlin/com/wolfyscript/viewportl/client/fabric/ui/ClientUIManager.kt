package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.viewportl.Viewportl
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

class ClientUIManager {

    val coroutineContext: CoroutineContext = Dispatchers.Default
    private val runtimes: MutableMap<Long, ClientRemoteUIRuntime> = mutableMapOf()

    fun getOrCreateRuntime(id: Long): ClientRemoteUIRuntime {
        return runtimes.computeIfAbsent(id) {
            ClientRemoteUIRuntime(Viewportl.get(), coroutineContext, id)
        }
    }

    fun getRuntime(id: Long): ClientRemoteUIRuntime? {
        return runtimes[id]
    }

    fun removeRuntime(id: Long): ClientRemoteUIRuntime? {
        val runtime = runtimes.remove(id)
        runtime?.close()
        return runtime
    }

}
