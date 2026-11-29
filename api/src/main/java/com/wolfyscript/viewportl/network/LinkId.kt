package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.identifier.toKey
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

/**
 * The wire identity of a link (value or interaction).
 *
 * Links are registered on the server in a [LinkIndex]; only this identity
 * (plus the link-specific data) crosses the network, never the providers.
 *
 * @param uuid a unique id for this link instance
 * @param type the type of the link (e.g. the key of the associated modifier)
 */
class LinkId(
    val uuid: UUID,
    val type: Key,
) {

    companion object {

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, LinkId> = StreamCodec.of(
            { output, link ->
                output.writeUUID(link.uuid)
                output.writeIdentifier(link.type.toMc())
            },
            { input ->
                LinkId(input.readUUID(), input.readIdentifier().toKey())
            }
        )

    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LinkId) return false

        if (uuid != other.uuid) return false

        return true
    }

    override fun hashCode(): Int {
        return uuid.hashCode()
    }

}
