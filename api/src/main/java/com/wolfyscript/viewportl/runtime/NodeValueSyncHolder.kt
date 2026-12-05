package com.wolfyscript.viewportl.runtime

import com.wolfyscript.viewportl.network.ValueType
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.modifier.ModifierData
import com.wolfyscript.viewportl.ui.modifier.ModifierNode
import com.wolfyscript.viewportl.ui.modifier.SyncValueHolder
import com.wolfyscript.viewportl.ui.modifier.TypedModifier
import com.wolfyscript.viewportl.ui.modifier.createTypedModifier
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

class NodeValueSyncHolder {

    private val valueSyncHandles = mutableListOf<ValueProviderSyncIndex.Handle>()
    internal val remoteSyncModifiers = mutableListOf<TypedModifier<*, *>>()

    fun <T : Any> createLink(view: View, provider: ValueProvider<T>, valueType: ValueType<T>): ValueProviderSyncIndex.Handle {
        require(view is ComposedView) { "Cannot create value link for non-composed views!" }
        val handle = view.valueSync.register(provider, valueType)
        valueSyncHandles.add(handle)
        return handle
    }

    fun <T: ModifierData<N>, N: ModifierNode> addRemoteSyncedModifier(layoutNode: LayoutNode, valueHolder: TypedModifier<T, N>) {
        if (valueHolder.value !is CustomPacketPayload) {
            return
        }
        if (valueHolder.value is SyncValueHolder<*>) {
            val remote = (valueHolder.value as SyncValueHolder<T>).linkAndCreateRemote(layoutNode)
            if (remote != null) {
                remoteSyncModifiers.add(valueHolder.type.createTypedModifier(remote))
                return
            }
        }
        remoteSyncModifiers.add(valueHolder)
    }

    fun clearModifiers() {
        remoteSyncModifiers.clear()
    }

    fun dispose() {
        valueSyncHandles.forEach { it.dispose() }
        valueSyncHandles.clear()
        clearModifiers()
    }

}