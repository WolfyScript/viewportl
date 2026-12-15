package com.wolfyscript.viewportl.registry

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.RegistryKey
import com.wolfyscript.scafall.registry.RegistryReference
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.ModifierType
import com.wolfyscript.viewportl.identifier.viewportl

object ViewportlRegistryTypes {

    val root = Key.viewportl("root")

    val measurePolicies: RegistryReference<MeasurePolicyType<*>> = create("measure_policies")

    val modifiers: RegistryReference<ModifierType<*, *>> = create("modifiers")

    val clientDrawers: RegistryReference<ClientDrawerType<*, *>> = create("client_drawers")

    /**
     * Creates a new viewportl specific reference to the registry
     */
    private fun <T> create(registryKey: String): RegistryReference<T> {
        return RegistryKey.of<T>(root, Key.viewportl(registryKey)).reference { Viewportl.get().registries }
    }

}