package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.viewportl.ui.LayoutNode

/**
 * Used to create side specific implementations of [Modifier] and [ModifierNode]
 *
 * This is a util to simplify the creation of modifier nodes that have different implementations on client and server.
 * While this is the default for [ModifierData.create] it is not mandatory and the [ModifierData.create] can be overridden (which is useful ).
 */
abstract class ModifierFactory {

    private val factories: MutableMap<Class<*>, FactoryFunction<*,*>> = mutableMapOf()

    fun <N: ModifierNode, D: ModifierData<out N>> registerFactory(type: Class<D>, factoryFn: FactoryFunction<N, D>) {
        factories.putIfAbsent(type, factoryFn)
    }

    fun <N: ModifierNode, D: ModifierData<out N>> create(data: D, layoutNode: LayoutNode): N {
        val factory = factories[data.javaClass] ?: error("No factory for ${data.javaClass}")

        @Suppress("UNCHECKED_CAST") // There can be no other type registered for this type
        val unsafeCastFactory: FactoryFunction<N,D> = factory as FactoryFunction<N,D>
        return unsafeCastFactory(data, layoutNode)
    }

    fun interface FactoryFunction<out N: ModifierNode, in D: ModifierData<out N>> {

        operator fun invoke(data: D, layoutNode: LayoutNode): N

    }
}
