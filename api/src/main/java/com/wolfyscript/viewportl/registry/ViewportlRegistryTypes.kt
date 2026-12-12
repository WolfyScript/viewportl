package com.wolfyscript.viewportl.registry

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.RegistryKey
import com.wolfyscript.scafall.registry.RegistryReference
import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.modifier.ClientDrawerType
import com.wolfyscript.viewportl.ui.modifier.ModifierType
import com.wolfyscript.viewportl.viewportl

object ViewportlRegistryTypes {

    val root = Key.viewportl("root")

    val measurePolicies: RegistryReference<MeasurePolicyType<*>> = create("measure_policies")

    val modifiers: RegistryReference<ModifierType<*, *>> = create("modifiers")

    val syncValueCodecs: RegistryReference<ValueType<*>> = create("sync_value_types")

    val clientDrawers: RegistryReference<ClientDrawerType<*, *>> = create("client_drawers")

    /**
     * Creates a new viewportl specific reference to the registry
     */
    private fun <T> create(registryKey: String): RegistryReference<T> {
        return RegistryKey.of<T>(root, Key.viewportl(registryKey)).reference { ScafallProvider.get().viewportl.registries }
    }

}