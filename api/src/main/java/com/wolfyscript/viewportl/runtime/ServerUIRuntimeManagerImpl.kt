/*
 *     viewportl - multiplatform GUI framework to easily create reactive GUIs
 *     Copyright (C) 2024  WolfyScript
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.Viewportl
import it.unimi.dsi.fastutil.longs.Long2ObjectMap
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*
import kotlin.coroutines.CoroutineContext

internal class ServerUIRuntimeManagerImpl(private val viewportl: Viewportl) : ServerUIRuntimeManager, CoroutineScope {

    /*
     * TODO: Rework runtime system.
     *  - Allow each Runtime to have an owner, that is never removed upon closing the view
     *  - Allow others to join it and therefor see the same state
     *  - Allow entities to "own" a runtime (like NPCs) with persistent data stores
     *  - Create multi-state UIs, where state from other viewers can be used within the shared runtime
     *    e.i. common section in the UI is same for all viewers, while other sections display player specific state
     */

    override val coroutineContext: CoroutineContext = Dispatchers.Default

    private val runtimes: Long2ObjectMap<CompositionRuntime> = Long2ObjectOpenHashMap()
    private val playerRuntimes: MutableMap<UUID, PlayerViewRuntimeImpl> = mutableMapOf()
    private val sharedUIRuntimes: MutableMap<Key, CompositionRuntime> = mutableMapOf()

    override fun createViewRuntime(
        id: Key,
        viewers: Set<UUID>,
        then: suspend (CompositionRuntime) -> Unit,
    ) {
        viewportl.onServerAvailable { server ->
            launch {
                val view: CompositionRuntime = if (viewers.size > 1) {
                    val owner = viewers.first()
                    val sharedView = sharedUIRuntimes[id] ?: server.uiFactory.createRuntime(
                        viewportl,
                        coroutineContext,
                        owner
                    )

                    for (viewer in viewers) {
                        val playerRuntimes =
                            playerRuntimes.getOrPut(viewer) { PlayerViewRuntimeImpl(viewer, viewportl) }
                        playerRuntimes.activeRuntime = sharedView
                        sharedView.addViewer(viewer)
                    }

                    sharedView
                } else {
                    val viewer = viewers.first()
                    playerRuntimes.getOrPut(viewer) { PlayerViewRuntimeImpl(viewer, viewportl) }
                        .getOwn(coroutineContext)
                }

                synchronized(runtimes) {
                    runtimes.put(view.id, view)
                }

                then(view)
            }
        }
    }

    override fun getPlayerRuntime(player: UUID): PlayerViewRuntime {
        return playerRuntimes.getOrPut(player) { PlayerViewRuntimeImpl(player, viewportl) }
    }

    override fun getViewRuntime(player: UUID): CompositionRuntime {
        return getPlayerRuntime(player).getOwn(coroutineContext)
    }

    override fun getRuntimeById(id: Long): UIRuntime? {
        synchronized(runtimes) {
            return runtimes[id]
        }
    }

}

