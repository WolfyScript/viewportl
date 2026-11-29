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
package com.wolfyscript.viewportl.spigotlike.gui.factories

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.common.gui.factories.ServerUIFactoryCommon
import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.runtime.*
import com.wolfyscript.viewportl.spigotlike.gui.inventoryui.interaction.SpigotLikeInvUIInteractionHandler
import org.bukkit.plugin.Plugin
import java.util.*
import kotlin.coroutines.CoroutineContext

abstract class SpigotLikeServerUIFactoryImpl(val bukkitPlugin: Plugin) : ServerUIFactoryCommon() {

    /**
     * Creates the [Renderer] used to render inventory-style views on this platform.
     */
    abstract fun createInventoryRenderer(): Renderer<*>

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
                ComposedView(
                    runtime,
                    viewer,
                    ServerInventoryViewBackend(
                        InventoryViewType.CHEST,
                        content,
                        createInventoryRenderer(),
                        SpigotLikeInvUIInteractionHandler(bukkitPlugin)
                    )
                )
            }
        )
    }

}
