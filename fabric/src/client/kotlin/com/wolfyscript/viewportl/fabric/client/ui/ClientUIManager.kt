package com.wolfyscript.viewportl.fabric.client.ui

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.viewportl
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

class ClientUIManager {

    val coroutineContext: CoroutineContext = Dispatchers.Default
    private val runtimes: MutableMap<Long, ClientRemoteUIRuntime> = mutableMapOf()

    fun getOrCreateRuntime(id: Long): ClientRemoteUIRuntime {
        return runtimes.computeIfAbsent(id) {
            ClientRemoteUIRuntime(ScafallProvider.get().viewportl, coroutineContext, id)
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
