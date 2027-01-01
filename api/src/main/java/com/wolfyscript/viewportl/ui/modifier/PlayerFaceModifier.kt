package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.component.ResolvableProfile

/**
 * Applies the [playerFace][PlayerFaceModifier] modifier with the given [data] to the stack, turning
 * the associated node into a player face display.
 *
 * See [PlayerFaceModifier] for details and the [PlayerFace][com.wolfyscript.viewportl.foundation.PlayerFace]
 * composable for the usual way to apply it.
 */
fun ModifierStackBuilder.playerFace(profile: () -> ResolvableProfile): ModifierStackBuilder {
    return push(
        ModifierTypes.playerFace.resolveOrThrow().createTypedModifier(PlayerFaceModifierDataImpl(
            SyncSlot.local(ValueTypes.RESOLVABLE_PROFILE, SourceValueProvider(profile))
        ))
    )
}

/**
 * A synced player-face modifier that displays a player's skin face on a layout node.
 *
 * @param profile the synced player profile whose skin face is displayed
 */
interface PlayerFaceModifier : ModifierData<PlayerFaceModifierNode>, SyncedModifierData<PlayerFaceModifierNode>, CustomPacketPayload {

    val profile: SyncSlot<ResolvableProfile>

    companion object {

        val ID: Identifier = Key.viewportl("modifier/player_face").toMc()
        val TYPE: CustomPacketPayload.Type<PlayerFaceModifier> = CustomPacketPayload.Type(ID)

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, PlayerFaceModifier> = StreamCodec.composite(
            SyncSlot.codec(ValueTypes.RESOLVABLE_PROFILE), PlayerFaceModifier::profile,
        ) { profile ->
            PlayerFaceModifierDataImpl(profile)
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

interface PlayerFaceModifierNode : ModifierNode, ClientDrawModifierNode {

    override val drawerKey: Key
        get() = ClientDrawerKeys.playerFace

    /** The view owning the node; used to re-resolve the profile provider on updates. */
    val view: View

    /** The provider of the synced player profile. */
    var profile: ValueProvider<ResolvableProfile>

}

class PlayerFaceModifierDataImpl(
    override val profile: SyncSlot<ResolvableProfile>,
) : PlayerFaceModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(profile)

    override fun create(layoutNode: LayoutNode): PlayerFaceModifierNode {
        return PlayerFaceModifierNodeImpl(
            profile = profile.resolveProvider(layoutNode.view),
        )
    }

    override fun update(node: PlayerFaceModifierNode) {
        node.profile = profile.resolveProvider(node.view)
    }

}

class PlayerFaceModifierNodeImpl(
    override var profile: ValueProvider<ResolvableProfile>,
) : LifecycleAwareModifierNode(), PlayerFaceModifierNode

internal fun Registry<ModifierType<*, *>>.registerPlayerFaceModifier() {
    register(
        ModifierTypes.playerFace.key.key,
        createModifierType(PlayerFaceModifier::class.java, PlayerFaceModifierNode::class.java, PlayerFaceModifier.STREAM_CODEC)
    )
}