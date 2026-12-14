package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.modifier.SyncedModifierData
import com.wolfyscript.viewportl.ui.modifier.TypedModifier
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

/**
 * Stores the remote counterparts of each modifier of a [LayoutNode] on the server-side that can be synchronized with clients.
 *
 * Additionally, holds handles to the associated [com.wolfyscript.viewportl.ui.SyncSlot]s and disposes them when required.
 */
class NodeValueSyncHolder {

    private val slotHandles = mutableListOf<ValueProviderSyncIndex.Handle>()
    internal val remoteSyncModifiers = mutableListOf<TypedModifier<*, *>>()

    fun addRemoteSyncedModifier(layoutNode: LayoutNode, valueHolder: TypedModifier<*, *>) {
        if (valueHolder.value !is CustomPacketPayload) {
            return
        }
        val data = valueHolder.value
        if (data is SyncedModifierData<*>) {
            registerSyncSlots(layoutNode, data)
        }
        remoteSyncModifiers.add(valueHolder)
    }

    private fun registerSyncSlots(layoutNode: LayoutNode, data: SyncedModifierData<*>) {
        val view = layoutNode.view
        require(view is ComposedView) { "Cannot register sync values for non-composed views!" }
        for (slot in data.syncSlots()) {
            val source = slot.source ?: continue
            @Suppress("UNCHECKED_CAST")
            slotHandles.add(view.valueSync.registerUnder(slot.uuid, source as ValueProvider<Any>, slot.valueType as ValueType<Any>))
        }
    }

    fun clearModifiers() {
        remoteSyncModifiers.clear()
        disposeSlotHandles()
    }

    private fun disposeSlotHandles() {
        slotHandles.forEach { it.dispose() }
        slotHandles.clear()
    }

    fun dispose() {
        disposeSlotHandles()
        remoteSyncModifiers.clear()
    }

}