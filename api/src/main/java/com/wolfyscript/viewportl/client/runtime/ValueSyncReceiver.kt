package com.wolfyscript.viewportl.client.runtime

import com.wolfyscript.viewportl.network.TypedValue
import com.wolfyscript.viewportl.network.ValueType
import java.lang.System.currentTimeMillis
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

interface ValueSyncReceiver {

    fun updateValues(values: Map<UUID, TypedValue<*>>)

    fun <T: Any> getValue(id: UUID, type: ValueType<T>): T?

}

class SimpleValueSyncReceiver : ValueSyncReceiver {

    private val valuesById = ConcurrentHashMap<UUID, Entry>()

    override fun updateValues(values: Map<UUID, TypedValue<*>>) {
        val time = currentTimeMillis()

        valuesById.keys.retainAll(values.keys)
        for ((id, entry) in values) {
            valuesById[id] = Entry(entry.value, time)
        }
        
    }

    override fun <T: Any> getValue(id: UUID, type: ValueType<T>): T? {
        val entry = valuesById[id]
        val rawValue = entry?.value
        if (rawValue != null) {
            if (!type.clazz.isInstance(rawValue)) throw IllegalArgumentException("Value $rawValue is not a type of $type")
            return type.clazz.cast(rawValue)
        }
        return null
    }

    class Entry (val value: Any, val timestamp: Long)

}
