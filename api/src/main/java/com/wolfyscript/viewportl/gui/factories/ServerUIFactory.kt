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
package com.wolfyscript.viewportl.gui.factories

import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.runtime.CompositionRuntime
import com.wolfyscript.viewportl.runtime.UIRuntime
import java.util.*
import kotlin.coroutines.CoroutineContext

interface ServerUIFactory {

    /**
     * Creates a new [UIRuntime] for the given [owner].
     *
     * Platform specific behaviour (frame driving, interaction handling, rendering, view creation)
     * is assembled by the platform into the returned [UIRuntime]
     * (usually a [CompositionRuntime][com.wolfyscript.viewportl.runtime.CompositionRuntime]),
     * so platforms only need to provide this single method.
     */
    fun createRuntime(
        viewportl: Viewportl,
        parentCoroutineContext: CoroutineContext,
        owner: UUID,
    ): CompositionRuntime

}
