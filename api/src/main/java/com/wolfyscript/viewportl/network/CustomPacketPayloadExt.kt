package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

fun <T : CustomPacketPayload> createViewportlCustomPacketPayloadType(id: String): CustomPacketPayload.Type<T> {
    return CustomPacketPayload.Type(Key.viewportl(id).toMc())
}