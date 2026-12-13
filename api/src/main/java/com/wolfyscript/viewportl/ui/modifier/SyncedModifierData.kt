package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.SyncSlot

/**
 * A [ModifierData] that carries one or more synced value [SyncSlot]s.
 *
 * The slots are the single declaration used by both sides of the value sync: the server registers each
 * slot's source under its uuid (see [com.wolfyscript.viewportl.runtime.NodeValueSyncHolder]), and the
 * client registers each slot's codec under its uuid (see [com.wolfyscript.viewportl.ui.LayoutNode]).
 *
 * @param N The concrete [ModifierNode] type produced and consumed by this data holder.
 */
interface SyncedModifierData<N : ModifierNode> : ModifierData<N> {

    /** The modifier's value slots in stable order — the single declaration used by both sides. */
    fun syncSlots(): List<SyncSlot<*>>

}