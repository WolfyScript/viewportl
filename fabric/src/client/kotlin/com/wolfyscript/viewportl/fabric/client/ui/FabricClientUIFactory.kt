package com.wolfyscript.viewportl.fabric.client.ui

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.common.gui.factories.ServerUIFactoryCommon
import com.wolfyscript.viewportl.fabric.client.ViewportlClientFabric
import com.wolfyscript.viewportl.gui.factories.ClientUIFactory
import com.wolfyscript.viewportl.runtime.UIRuntime
import java.util.*
import kotlin.coroutines.CoroutineContext

/**
 * The client-side [GuiFactory][com.wolfyscript.viewportl.gui.factories.ServerUIFactory].
 *
 * The client does not run its own compositions: both inventory UIs and custom UIs are
 * driven by state sent from the server. Runtimes are created per server runtime id
 * via [ClientUIManager] in response to payloads.
 */
class FabricClientUIFactory(val viewportlClient: ViewportlClientFabric) : ClientUIFactory {

    override fun createRemoteSyncedRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
    ): UIRuntime {
        return viewportlClient.runtimeManager.getOrCreateRuntime(1)
    }

    override fun createLocalRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
    ) {
        TODO("Not yet implemented")
    }

}
