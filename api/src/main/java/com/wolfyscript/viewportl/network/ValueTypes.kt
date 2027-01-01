package com.wolfyscript.viewportl.network

import com.wolfyscript.viewportl.ui.modifier.TextScale
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ResolvableProfile

object ValueTypes {

    val STRING = ValueType(ByteBufCodecs.STRING_UTF8, String::class.java)
    val INT = ValueType(ByteBufCodecs.INT, Int::class.javaObjectType)
    val FLOAT = ValueType(ByteBufCodecs.FLOAT, Float::class.javaObjectType)

    val OPTIONAL_STACK = ValueType(ItemStack.OPTIONAL_STREAM_CODEC, ItemStack::class.java)
    val RESOLVABLE_PROFILE = ValueType(ResolvableProfile.STREAM_CODEC, ResolvableProfile::class.java)
    val COMPONENT = ValueType(ComponentSerialization.STREAM_CODEC, Component::class.java)

}
