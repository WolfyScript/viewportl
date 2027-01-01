package com.wolfyscript.viewportl.example

import androidx.compose.runtime.Composable
import com.wolfyscript.scafall.adventure.deser
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.*
import com.wolfyscript.viewportl.ui.layout.dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.modifier.*
import com.wolfyscript.viewportl.ui.viewProperties
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.world.item.component.ResolvableProfile

/**
 * Example for the [PlayerFace] foundation component.
 *
 * The faces are synced player profiles: the client extracts the flat skin face (and hat layer) via
 * MC's own `PlayerFaceExtractor`, over the widget's black background. Two sizes show the [size]
 * parameter. The name-based profile resolves to the player's skin when the name can be resolved,
 * and falls back to the default skin otherwise.
 */
@Composable
fun PlayerFaceTest() {
    viewProperties(Key.viewportl("player_face")) {
        title("<b>Player Face")
        size(8.slots, 5.slots)
    }

    // Name-based profile: resolved client-side via the session server, default skin if unknown
    val profile = ResolvableProfile.createUnresolved("Steve")

    Column(Modifier.fillMaxSize().texture(Key.minecraft("recipe_book/overlay_recipe")).padding(8.dp)) {
        Text(Modifier.padding(bottom = 6.dp), value = { "Default and double-sized faces:".deser() })
        Row(Modifier.padding(bottom = 4.dp)) {
            PlayerFace(Modifier.padding(end = 8.dp), profile)
            PlayerFace(Modifier.padding(end = 8.dp), profile, size = 40.dp)
        }
    }
}