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

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.Viewportl
import java.util.*

/**
 * Handles the general GUI API and acts as an entry point to the whole creation of [UIRuntime]s.
 */
interface ServerUIRuntimeManager {

    companion object {

        fun create(viewportl: Viewportl): ServerUIRuntimeManager = ServerUIRuntimeManagerImpl(viewportl)

    }

    /**
     * Creates a new view for the specified viewers, with the specified GUI.
     *
     * @param viewers The viewers of this view.
     */
    fun createViewRuntime(id: Key, viewers: Set<UUID>, then: suspend (CompositionRuntime) -> Unit)

    fun getPlayerRuntime(player: UUID): PlayerViewRuntime

    fun getViewRuntime(player: UUID): CompositionRuntime

    /**
     * Gets the [UIRuntime] with the given [id], or null if no such runtime exists.
     */
    fun getRuntimeById(id: Long): UIRuntime?

}

