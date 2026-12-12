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

package com.wolfyscript.viewportl.common.registry

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.registry.RegistryKey
import com.wolfyscript.scafall.registry.RegistryReference
import com.wolfyscript.scafall.registry.RegistrySimple
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.network.SyncValueTypes.registerValueSyncCodecs
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.registry.ViewportlRegistries
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.registerMeasurePolicies
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.ModifierType
import com.wolfyscript.viewportl.ui.modifier.registerModifierTypes

class CommonViewportlRegistries(val viewportl: Viewportl) : ViewportlRegistries {

    private val rootRegistry = RegistrySimple<Registry<*>>(ViewportlRegistryTypes.root)

    fun initRegistries() {
        createRegistry(ViewportlRegistryTypes.measurePolicies) {
            RegistrySimple<MeasurePolicyType<*>>(it).registerMeasurePolicies()
        }
        createRegistry(ViewportlRegistryTypes.modifiers) {
            RegistrySimple<ModifierType<*,*>>(it).registerModifierTypes()
        }
        createRegistry(ViewportlRegistryTypes.syncValueCodecs) {
            RegistrySimple<ValueType<*>>(it).registerValueSyncCodecs()
        }
        // The client drawers are registered by the client module (e.g. fabric), so this
        // registry starts out empty here.
        createRegistry(ViewportlRegistryTypes.clientDrawers) {
            RegistrySimple<ClientDrawerType<*, *>>(it)
        }
    }

    fun <T> createRegistry(type: RegistryReference<T>, loader: (key: Key) -> Registry<T>) {
        val registry = loader(type.key.registry)
        rootRegistry.register(type.key.registry, registry)
    }

    override fun <T> get(type: RegistryKey<T>): Result<Registry<T>> {
        val registry = rootRegistry[type.registry]
            ?: return Result.failure(IllegalArgumentException("No registry found for ${type.registry}"))
        return Result.success(registry as Registry<T>)
    }
}