package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.gui.model.DataStoreMap
import com.wolfyscript.viewportl.gui.model.SimpleDataStoreMap
import com.wolfyscript.viewportl.network.CloseCustomUI
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.LinkIndex
import com.wolfyscript.viewportl.network.OpenCustomUI
import com.wolfyscript.viewportl.ui.ModelNodeApplier
import kotlinx.coroutines.Job
import java.util.*
import kotlin.coroutines.CoroutineContext

/**
 * An implementation of the [UIRuntime], used on both the server and the client wherever the composition is handled.
 *
 * It manages the [View]s of its viewers, the coroutine scope and clock that drive them,
 * and the data stores. Platform specific behaviour is attached as components instead of
 * subclasses:
 * - [frameDriver] drives the frames of [frameClock],
 * - [viewFactory] creates a [View] per viewer,
 */
open class CompositionRuntime(
    override val viewportl: Viewportl,
    parentCoroutineContext: CoroutineContext,
    override val owner: UUID,
    override val id: Long = nextId(),
    val frameDriver: FrameDriver,
    val viewFactory: ViewFactory = { runtime, viewer, content ->
        ComposedView(
            runtime,
            viewer,
            ServerComposeViewBackend(content) { root, _, _ ->
                ModelNodeApplier(root)
            }
        )
    },
) : UIRuntime {

    val job = Job(parentCoroutineContext[Job])

    /**
     * The registry of this runtime's [links][com.wolfyscript.viewportl.network.LinkId]
     * (value links and interaction links). Cleared when the runtime is closed.
     */
    override val linkIndex = LinkIndex()

    override val frameClock = BroadcastFrameClock {}
    override val coroutineContext: CoroutineContext = parentCoroutineContext + frameClock + job

    final override val viewers: Set<UUID>
        field = mutableSetOf<UUID>()

    final override val views: Map<UUID, View>
        field = mutableMapOf()

    private var content: (@Composable () -> Unit)? = null

    // TODO: Rework data storage
    override val sharedStore: DataStoreMap = SimpleDataStoreMap()
    private val viewerStores: MutableMap<UUID, SimpleDataStoreMap> = mutableMapOf()

    override fun getViewerStore(viewer: UUID): DataStoreMap {
        return viewerStores[viewer] ?: throw IllegalStateException("Viewer $viewer not part of runtime")
    }

    init {
        frameDriver.start(this)
    }

    /**
     * Sets the content of this runtime.
     *
     * All open views are closed and recreated with the new content.
     */
    fun setContent(content: @Composable () -> Unit) {
        this.content = content
        for (view in views.values) {
            view.close()
        }
        views.clear()
        for (viewer in viewers) {
            views[viewer] = viewFactory.create(this, viewer, content)
        }
    }

    override fun addViewer(uuid: UUID) {
        if (viewers.add(uuid)) {
            viewerStores[uuid] = SimpleDataStoreMap()
            content?.let { views[uuid] = viewFactory.create(this, uuid, it) }
        }
    }

    override fun removeViewer(uuid: UUID) {
        viewers.remove(uuid)
        viewerStores.remove(uuid)
        views.remove(uuid)?.close()
    }

    override fun open() {
        for (view in views.values) {
            view.open()
        }
    }

    override fun close() {
        for (view in views.values) {
            view.close()
        }
        views.clear()
        content = null
        linkIndex.clear()
        for (viewer in viewers) {
            ComposePayloadSender.send(viewer, CloseCustomUI(id))
        }
        job.cancel()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        val that = other as CompositionRuntime
        return id == that.id
    }

    override fun hashCode(): Int {
        return Objects.hash(id)
    }

    companion object {

        private var NEXT_ID = Long.MIN_VALUE

        /**
         * Generates the next unique runtime id.
         */
        fun nextId(): Long {
            return NEXT_ID++
        }

    }

    fun interface ViewFactory {

        fun create(runtime: CompositionRuntime, viewer: UUID, content: @Composable () -> Unit): View

    }

}
