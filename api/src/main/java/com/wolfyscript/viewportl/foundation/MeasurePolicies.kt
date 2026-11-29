package com.wolfyscript.viewportl.foundation

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.scafall.registry.referenced
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.ui.EmptyMeasurePolicyImpl
import com.wolfyscript.viewportl.ui.measurement.MeasurePolicyType
import com.wolfyscript.viewportl.ui.measurement.RootMeasurePolicy
import com.wolfyscript.viewportl.viewportl

/**
 * Registry of all available measure policy types in the Viewportl layout system.
 *
 * Each property holds a [ValueReference] to a specific [MeasurePolicyType] resolved
 * from the Viewportl measure policy registry. These references are used to look up
 * concrete [MeasurePolicyType] implementations by their registry key when building
 * layout nodes.
 */
object MeasurePolicies {

    val box = create<MeasurePolicyType<BoxMeasurePolicy>>("box")
    val boxEmpty = create<MeasurePolicyType<EmptyBoxMeasurePolicy>>("box_empty")
    val row = create<MeasurePolicyType<RowMeasurePolicy>>("row")
    val column = create<MeasurePolicyType<ColumnMeasurePolicy>>("column")
    val flow = create<MeasurePolicyType<FlowMeasurePolicy>>("flow")
    val empty = create<MeasurePolicyType<EmptyMeasurePolicyImpl>>("empty")
    val root = create<MeasurePolicyType<RootMeasurePolicy>>("root")
    val slot = create<MeasurePolicyType<SlotMeasurePolicy>>("slot")

    private inline fun <reified T: MeasurePolicyType<*>> create(key: String) : ValueReference<MeasurePolicyType<*>, T> {
        return ViewportlRegistryTypes.measurePolicies.key.referenced<MeasurePolicyType<*>, T>(Key.viewportl(key)).reference { ScafallProvider.get().viewportl.registries }
    }

}