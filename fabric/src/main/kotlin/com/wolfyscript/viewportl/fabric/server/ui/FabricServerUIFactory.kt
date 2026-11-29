package com.wolfyscript.viewportl.fabric.server.ui

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.common.gui.factories.ServerUIFactoryCommon
import com.wolfyscript.viewportl.network.LinkIndex
import com.wolfyscript.viewportl.runtime.ComposedView
import com.wolfyscript.viewportl.runtime.CompositionRuntime
import com.wolfyscript.viewportl.runtime.PulseFrameDriver
import com.wolfyscript.viewportl.runtime.ServerComposeViewBackend
import com.wolfyscript.viewportl.ui.RemoteNodeApplier
import java.util.*
import kotlin.coroutines.CoroutineContext

class FabricServerUIFactory : ServerUIFactoryCommon() {

    override fun createRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
        owner: UUID,
    ): CompositionRuntime {
        return CompositionRuntime(
            viewportl = viewportl,
            parentCoroutineContext = parentCoroutineContext,
            owner = owner,
            frameDriver = PulseFrameDriver(),
            viewFactory = { runtime, viewer, content ->
                ComposedView(runtime, viewer, ServerComposeViewBackend(content) { root, runtime, viewer ->
                    RemoteNodeApplier(root, runtime.id, viewer, LinkIndex())
                })
            }
        )
    }

}
