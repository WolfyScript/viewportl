package com.wolfyscript.viewportl.fabric.client.ui

import androidx.compose.runtime.BroadcastFrameClock
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.gui.model.DataStoreMap
import com.wolfyscript.viewportl.gui.model.SimpleDataStoreMap
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CustomUIClose
import com.wolfyscript.viewportl.network.LinkIndex
import com.wolfyscript.viewportl.runtime.ClientRemoteViewBackend
import com.wolfyscript.viewportl.runtime.CompositionRuntime
import com.wolfyscript.viewportl.runtime.UIRuntime
import kotlinx.coroutines.Job
import net.minecraft.client.Minecraft
import java.util.*
import kotlin.coroutines.CoroutineContext

/**
 * The client-side [CompositionRuntime], one per server runtime (keyed by the server runtime id).
 *
 * The client does not compose or interact: its views are driven by payloads from
 * the server, laid out and rendered on the client thread.
 *
 * An empty composition is installed up front so that [addViewer] creates a
 * [ClientRemoteView] per viewer.
 */
class ClientRemoteUIRuntime(
    override val viewportl: Viewportl,
    parentCoroutineContext: CoroutineContext,
    override val id: Long,
) : UIRuntime {

    override val sharedStore: DataStoreMap = SimpleDataStoreMap()
    override val linkIndex = LinkIndex()

    val job = Job(parentCoroutineContext[Job])
    override val frameClock = BroadcastFrameClock {}
    override val coroutineContext: CoroutineContext = parentCoroutineContext + frameClock + job

    override val owner: UUID = Minecraft.getInstance().gameProfile.id()
    val currentView: ClientRemoteView = ClientRemoteView(this, owner, ClientRemoteViewBackend())
    override val views: Map<UUID, ClientRemoteView> = mapOf(owner to currentView)
    override val viewers: Set<UUID> = setOf(owner)

    override fun getViewerStore(viewer: UUID): DataStoreMap {
        return SimpleDataStoreMap()
    }

    override fun open() {
        views[owner]?.open()
    }

    override fun addViewer(uuid: UUID) {
    }

    override fun removeViewer(uuid: UUID) {

    }

    override fun close() {
        views[owner]?.close()
        linkIndex.clear()
        ComposePayloadSender.send(owner, CustomUIClose(id))
    }

}
