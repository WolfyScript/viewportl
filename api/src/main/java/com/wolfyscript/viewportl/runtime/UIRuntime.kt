package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.gui.model.StoreOwner
import com.wolfyscript.viewportl.network.LinkIndex
import kotlinx.coroutines.CoroutineScope
import java.util.UUID

/**
 * The [UIRuntime], manages the [View(s)][View] of a UI interface for one or more players.
 *
 * It keeps track of the state across configuration changes (closing and reopening UIs),
 * provides the timings for UI updates and rendering, and manages the viewers.
 *
 * The common implementation is [CompositionRuntime]; platform specific behaviour
 * (frame driving, interaction handling, rendering, view creation) is attached to it
 * as components instead of subclasses.
 */
interface UIRuntime : CoroutineScope, StoreOwner {

    val id: Long

    /**
     * The clock that drives the timings of this runtime.
     *
     * Open views consume these frames to drive recomposition, layout and rendering,
     * so that viewers with different views all use the correct timings and stay synced.
     */
    val frameClock: BroadcastFrameClock

    /**
     * The registry of this runtime's [links][com.wolfyscript.viewportl.network.LinkId]
     * (value links and interaction links).
     *
     * On the server, interactions reported by the client (via
     * [InvokeInteraction][com.wolfyscript.viewportl.network.InvokeInteraction]) are resolved
     * in this index. On the client, the index is unused.
     */
    val linkIndex: LinkIndex



    /**
     * Opens the views of all current viewers.
     */
    fun open()

    fun addViewer(uuid: UUID)

    fun removeViewer(uuid: UUID)

    /**
     * Closes all views, disposes the attached components and cancels the runtime's scope.
     */
    fun close()

    val views: Map<UUID, View>

    val owner: UUID

    /**
     * Gets the viewers that are handled by this runtime.
     * When using these UUIDS, make sure the associated player is actually online!
     */
    val viewers: Set<UUID>

    val viewportl: Viewportl

}
