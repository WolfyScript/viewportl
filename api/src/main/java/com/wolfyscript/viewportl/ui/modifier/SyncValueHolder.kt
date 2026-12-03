package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.LayoutNode

interface SyncValueHolder<out M: ModifierData<*>> {
    
    fun linkAndCreateRemote(layoutNode: LayoutNode): M?

}