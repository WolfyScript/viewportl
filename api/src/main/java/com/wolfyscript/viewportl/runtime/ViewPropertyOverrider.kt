package com.wolfyscript.viewportl.runtime

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.ui.ViewPropertiesOverride

/**
 * A [View] whose [properties][com.wolfyscript.viewportl.ui.ViewProperties] can be
 * overridden from within a Composition.
 *
 * The [viewProperties][com.wolfyscript.viewportl.ui.viewProperties] composable uses this to
 * modify the properties when a Composable joins the Composition, and to remove the
 * modification automatically when it leaves.
 */
interface ViewPropertyOverrider {

    fun overrideProperties(key: Key, properties: ViewPropertiesOverride)

    fun removePropertiesOverride(key: Key)

}
