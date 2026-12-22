package com.wolfyscript.viewportl.client.fabric.ui

import com.wolfyscript.viewportl.Viewportl
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

class ClientUIManager {

    val coroutineContext: CoroutineContext = Dispatchers.Default
    private val runtimes: MutableMap<Long, ClientRemoteUIRuntime> = mutableMapOf()
    var activeRuntime: Long? = null
        private set

    fun getOrCreateRuntime(id: Long): ClientRemoteUIRuntime {
        val runtime = runtimes.computeIfAbsent(id) {
            ClientRemoteUIRuntime(Viewportl.get(), coroutineContext, id)
        }
        activeRuntime = id
        return runtime
    }

    fun getRuntime(id: Long): ClientRemoteUIRuntime? {
        return runtimes[id]
    }

    fun removeRuntime(id: Long): ClientRemoteUIRuntime? {
        val runtime = runtimes.remove(id)
        runtime?.close()
        activeRuntime = null
        return runtime
    }

}
