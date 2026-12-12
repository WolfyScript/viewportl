package com.wolfyscript.viewportl.network

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.scafall.registry.referenced
import com.wolfyscript.viewportl.registry.ViewportlRegistryTypes
import com.wolfyscript.viewportl.ui.modifier.TextScale
import com.wolfyscript.viewportl.viewportl
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.world.item.ItemStack

object SyncValueTypes {

    val int = create<ValueType<Int>>("int")
    val varInt = create<ValueType<Int>>("var_int")
    val long = create<ValueType<Long>>("long")
    val varLong = create<ValueType<Long>>("var_long")
    val bool = create<ValueType<Boolean>>("boolean")
    val float = create<ValueType<Float>>("float")
    val string = create<ValueType<String>>("string")
    val component = create<ValueType<Component>>("component")
    val itemStack = create<ValueType<ItemStack>>("item_stack")
    val textScale = create<ValueType<TextScale>>("text_scale")

    private inline fun <reified T: ValueType<*>> create(key: String) : ValueReference<ValueType<*>, T> {
        return ViewportlRegistryTypes.syncValueCodecs.key.referenced<ValueType<*>, T>(Key.viewportl(key)).reference { ScafallProvider.get().viewportl.registries }
    }

    fun Registry<ValueType<*>>.registerValueSyncCodecs(): Registry<ValueType<*>> {
        register(int.key.key, ValueType(ByteBufCodecs.INT, Int::class.java))
        register(varInt.key.key, ValueType(ByteBufCodecs.VAR_INT, Int::class.java))
        register(long.key.key, ValueType(ByteBufCodecs.VAR_LONG, Long::class.java))
        register(varLong.key.key, ValueType(ByteBufCodecs.VAR_LONG, Long::class.java))
        register(bool.key.key, ValueType(ByteBufCodecs.BOOL, Boolean::class.java))
        register(float.key.key, ValueType(ByteBufCodecs.FLOAT, Float::class.java))
        register(string.key.key, ValueType(ByteBufCodecs.STRING_UTF8, String::class.java))

        register(component.key.key, ValueType(ComponentSerialization.STREAM_CODEC, Component::class.java))
        register(itemStack.key.key, ValueType(ItemStack.STREAM_CODEC, ItemStack::class.java))

        register(textScale.key.key, ValueType(TextScale.STREAM_CODEC, TextScale::class.java))
        return this
    }

}

