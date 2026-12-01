package com.wolfyscript.viewportl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.remember
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.runtime.ViewPropertyOverrider
import com.wolfyscript.viewportl.runtime.InventoryViewType
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.gui.model.LocalView
import net.kyori.adventure.text.Component
import kotlin.math.min

/**
 * Configures the current properties of the viewport.
 *
 * When the Composable joins the composition it overrides the view properties with the ones defined in [config].
 * Overrides are stored in a stack, so the values in the last added override take precedence.
 * Overrides may choose to not override specific values in which case it uses the existing value.
 *
 * Once the Composable leaves the composition the override is removed and the view properties are recalculated based on
 * the previously added overrides.
 *
 * The [key] identifies the properties override and must be unique.
 *
 * #### Warning
 * Overriding the properties may cause the Inventory to reopen and cause the mouse cursor position to reset!
 *
 * **Modifying the dimensions will cause a complete relayout**, so this function should be used sparingly!
 */
@Composable
fun viewProperties(key: Key, config: ViewPropertyScope.() -> Unit) {
    val view = LocalView.current
    remember(config, key) { ViewPropertiesModifier(view, key, config) }
}

class ViewProperties(
    val inventoryType: Type = Type(InventoryViewType.CHEST),
    val dimensions: Dimensions,
    val title: Title,
) {

    class Title(
        val component: Component?,
    )

    class Dimensions(
        val width: Dp,
        val height: Dp,
    ) {
        /*
     * Inventory UI specific properties
     */
        val inventoryWidth = 9
        val inventoryHeight
            get() = height.roundToSlots().coerceAtMost(6)
        val inventorySize: Int
            get() = min(54, height.roundToSlots() * 9)
    }

    class Type(
        val type: InventoryViewType,
    )

}

class ViewPropertiesOverride(
    val type: ViewProperties.Type? = null,
    val dimensions: ViewProperties.Dimensions? = null,
    val title: ViewProperties.Title? = null,
) {

    fun override(parentOverride: ViewPropertiesOverride?): ViewPropertiesOverride {
        if (parentOverride != null) {
            return ViewPropertiesOverride(
                type = type ?: parentOverride.type,
                dimensions = dimensions ?: parentOverride.dimensions,
                title = title ?: parentOverride.title,
            )
        }
        return this
    }


}

class ViewPropertiesModifier(val view: View, val key: Key, val config: ViewPropertyScope.() -> Unit) :
    RememberObserver {

    private val overrider: ViewPropertyOverrider? = view as? ViewPropertyOverrider

    override fun onRemembered() {
        val scope = ViewPropertyScopeImpl()
        scope.config()
        overrider?.overrideProperties(key, scope.build())
    }

    override fun onForgotten() {
        overrider?.removePropertiesOverride(key)
    }

    override fun onAbandoned() {
        overrider?.removePropertiesOverride(key)
    }

}

interface ViewPropertyScope {

    fun title(title: String) = title(title.deser())

    fun title(title: Component)

    fun size(width: Dp, height: Dp)

    fun type(type: InventoryViewType)

}

class ViewPropertyScopeImpl : ViewPropertyScope {

    var title: ViewProperties.Title? = null
    var dimensions: ViewProperties.Dimensions? = null
    var type: ViewProperties.Type? = null

    override fun title(title: Component) {
        this.title = ViewProperties.Title(title)
    }

    override fun size(
        width: Dp,
        height: Dp,
    ) {
        this.dimensions = ViewProperties.Dimensions(width, height)
    }

    override fun type(type: InventoryViewType) {
        this.type = ViewProperties.Type(type)
    }

    internal fun build(): ViewPropertiesOverride {
        return ViewPropertiesOverride(type, dimensions, title)
    }

}