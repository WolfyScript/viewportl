package com.wolfyscript.viewportl.ui

import com.wolfyscript.scafall.registry.ValueReference
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.Offset
import com.wolfyscript.viewportl.ui.modifier.*
import kotlin.reflect.KClass
import kotlin.reflect.cast

class ModifierStackImpl() : ModifierStack {

    companion object {
        private const val ReuseNode = 0
        private const val UpdateNode = 1
        private const val ReplaceNode = 2

        fun modifierDataAction(prev: ModifierData<*>, next: ModifierData<*>): Int {
            if (prev == next) {
                return ReuseNode
            }
            if (prev::class.java == next::class.java) {
                return UpdateNode
            }
            return ReplaceNode
        }
    }

    internal var data: List<TypedModifier<*, *>> = emptyList()
    override val modifiers: ArrayDeque<ModifierNode> = ArrayDeque()
    private var attached: Boolean = false

    /**
     * The snapshots of modifications after each [LayoutModifierNode].
     *
     * We keep those for future improvements like
     * multiple [com.wolfyscript.viewportl.ui.modifier.InventoryDrawModifierNode]s and other [ModifierNode]s that may use the layout info closest to them.
     * At the moment only the first entry is important, as it reflects the final modification step.
     */
    private val modificationSnapshots: MutableList<LayoutModification> = mutableListOf()

    override val outerCoordinateSystem: LayoutCoordinates?
        get() {
            return layoutCoordinates.firstOrNull { it != null }
        }

    override val innerMeasurements: MeasureModification? = null

    private var layoutCoordinates: Array<LayoutCoordinates?> = emptyArray()

    /**
     * The pre-calculated viewport-space bounds of the [ClientDrawModifierNode]s in this stack,
     * parallel to [modifiers]. Filled by the draw-preparation pass (see `prepareDrawTree`).
     */
    private var drawBounds: Array<DrawBounds?> = emptyArray()

    /**
     * Whether the layout modification was performed and produced up-to-date [modificationSnapshots]
     */
    private var performedLayoutModification: Boolean = false

    /**
     * The accumulated [MeasureModification.placementOffset]s of all [LayoutModifierNode]s,
     * calculated by [modifyLayout].
     */
    internal var contentPlacementOffset: Offset = Offset.Zero
        private set

    /**
     * The outermost [LayoutModifierNode] that declared a [MeasureModification.clip], and its
     * clip rectangle (in the modifier's own coordinate space). Both are set by [modifyLayout].
     */
    internal var clipModifier: ModifierNode? = null
        private set
    internal var clip: DrawBounds? = null
        private set

    fun update(layoutNode: LayoutNode, stackBuilder: ModifierStackBuilder) {
        val previousData = data
        data = stackBuilder.data
        if (previousData.size == data.size) {
            for ((index, prev) in previousData.withIndex()) {
                val next = data[index]
                val modifier = modifiers[index]
                when (modifierDataAction(prev.value, next.value)) {
                    ReuseNode -> {
                        // Do nothing
                    }

                    UpdateNode -> {
                        invalidateCache() // TODO: only remove those that have changed?
                        updateModifierUnsafe(next, modifier)
                    }

                    ReplaceNode -> {
                        // The diff reconciles the whole stack at once, so there is nothing
                        // left for this loop to do.
                        structuralChange(layoutNode, previousData)
                        return
                    }
                }
            }
        } else if (previousData.isEmpty()) {
            invalidateCache()
            modifiers.clear() // Modifiers should be empty already! just make sure... maybe an assert would be better
            for (newData in data) {
                val modifier = newData.value.create(layoutNode)
                modifiers += modifier
                if (attached) {
                    if (modifier is LifecycleAwareModifierNode) {
                        modifier.attach(layoutNode)
                    }
                }
            }
        } else if (data.isEmpty()) {
            invalidateCache()
            for (node in modifiers) {
                if (node is LifecycleAwareModifierNode) {
                    node.detach()
                }
            }
            modifiers.clear()
        } else {
            structuralChange(layoutNode, previousData)
        }

    }

    /**
     * Reconciles the [modifiers] with the new [data], reusing as many nodes as possible:
     * nodes of structurally equal entries are kept untouched, nodes of entries with the same
     * modifier-data class are reused and updated in place, and only the remaining slots are
     * created or detached (see [ModifierStackDiff]).
     */
    private fun structuralChange(layoutNode: LayoutNode, previousData: List<TypedModifier<*, *>>) {
        invalidateCache()
        val plan = ModifierStackDiff.compute(previousData, data)

        // Nodes without a slot in the new stack are detached and dropped.
        for (oldIndex in plan.removedOldIndices) {
            (modifiers[oldIndex] as? LifecycleAwareModifierNode)?.detach()
        }

        // Rebuild the stack in the new order, reusing the matched nodes.
        val newModifiers = ArrayList<ModifierNode>(data.size)
        for (op in plan.ops) {
            val modifier = when (op) {
                is ModifierStackDiff.Op.Reuse -> {
                    val existing = modifiers[op.oldIndex]
                    if (op.update) {
                        updateModifierUnsafe(data[op.newIndex], existing)
                    }
                    existing
                }

                is ModifierStackDiff.Op.Create -> {
                    data[op.newIndex].value.create(layoutNode).also { created ->
                        if (attached) {
                            if (created is LifecycleAwareModifierNode) {
                                created.attach(layoutNode)
                            }
                        }
                    }
                }
            }
            newModifiers += modifier
        }
        modifiers.clear()
        modifiers += newModifiers
    }

    private fun <T : ModifierData<N>, N : ModifierNode> updateModifierUnsafe(
        next: TypedModifier<T, N>,
        modifier: ModifierNode,
    ) {
        if (!next.type.nodeType.isInstance(modifier)) {
            throw IllegalStateException("Failed to update Modifier: Cannot convert $modifier to ${next.type}")
        }
        next.value.update(next.type.nodeType.cast(modifier))
    }

    private fun invalidateCache() {
        performedLayoutModification = false
        modificationSnapshots.clear()
        layoutCoordinates = emptyArray()
        drawBounds = emptyArray()
        contentPlacementOffset = Offset.Zero
        clipModifier = null
        clip = null
    }

    override fun getClosestCoordinateSystemFor(modifier: ModifierNode): LayoutCoordinates? {
        var index = modifiers.indexOf(modifier)
        var coords: LayoutCoordinates? = null
        while (coords == null && index >= 0 && index < layoutCoordinates.size) {
            coords = layoutCoordinates[index--]
        }
        return coords
    }

    /**
     * Resets the draw bounds cache to match the current [modifiers].
     * Called by the draw-preparation pass (see `prepareDrawTree`) before recalculating bounds.
     */
    internal fun resetDrawBounds() {
        drawBounds = arrayOfNulls(modifiers.size)
    }

    /**
     * Stores the pre-calculated [bounds] for the modifier at the given [index].
     * Called by the draw-preparation pass (see `prepareDrawTree`).
     */
    internal fun setDrawBoundsAt(index: Int, bounds: DrawBounds?) {
        if (index in drawBounds.indices) {
            drawBounds[index] = bounds
        }
    }

    override fun getDrawBoundsFor(modifier: ModifierNode): DrawBounds? {
        return drawBounds.getOrNull(modifiers.indexOf(modifier))
    }

    override fun modifyMeasure(
        nodeConstraints: Constraints,
        nodeIntrinsics: IntrinsicMeasureBlock,
    ): LayoutModification {
        if (modifiers.isEmpty()) return SimpleLayoutModification(nodeConstraints) { it }
        if (performedLayoutModification) {
            return modificationSnapshots.lastOrNull() ?: SimpleLayoutModification(nodeConstraints) { it }
        }

        for (index in modifiers.indices) {
            val modifier = modifiers[index]
            if (modifier !is LayoutModifierNode) continue

            val scope: LayoutModifyScope = SimpleLayoutModifyScope(
                DelegateIntrinsicModifyIncomingScope(index, nodeIntrinsics, modifiers)
            )
            val latestModification = with(modifier) {
                scope.modify(modificationSnapshots.lastOrNull()?.constraints ?: nodeConstraints)
            }
            modificationSnapshots.add(latestModification)
        }
        performedLayoutModification = true
        return modificationSnapshots.lastOrNull() ?: SimpleLayoutModification(nodeConstraints) { it }
    }

    override fun modifyLayout(coordinates: LayoutCoordinates): MeasureModification {
        if (modificationSnapshots.isEmpty()) {
            return SimpleMeasureModification(coordinates.width, coordinates.height)
        }

        // Maps the calculated layout offset and dimensions to each modifier node
        val layoutCoordinates: Array<LayoutCoordinates?> = arrayOfNulls(modifiers.size)
        val layoutNodeIndices = modifiers.withIndex().filter { it.value is LayoutModifierNode }.map { it.index }

        var state: MeasureModification = SimpleMeasureModification(
            coordinates.width,
            coordinates.height,
            position = Offset.Zero
        )
        var layoutCoords = coordinates
        // Accumulates the children-placement offsets and the outermost clip declaration
        // while walking the modifiers bottom-up (innermost first).
        var placementOffset = Offset.Zero
        var clipModifier: ModifierNode? = null
        var clip: DrawBounds? = null
        for ((snapshotIdx, layoutModIdx) in layoutNodeIndices.asReversed().withIndex()) {
            val modifier = modifiers[layoutModIdx]
            val modification = modificationSnapshots[modificationSnapshots.size - 1 - snapshotIdx]
            val scope = SimpleMeasureModifyScope(modification.constraints)
            state = with(modification) { scope.measure(state) }

            placementOffset += state.placementOffset
            if (state.clip != null) {
                // The walk ends at the outermost modifier, so the last declaration wins.
                clipModifier = modifier
                clip = state.clip
            }

            val modLayoutCoords = LayoutCoordinates(null, state.measuredWidth, state.measuredHeight, state.position)
            layoutCoords.parent = modLayoutCoords
            layoutCoords = modLayoutCoords
            layoutCoordinates[layoutModIdx] = modLayoutCoords
        }
        this.layoutCoordinates = layoutCoordinates
        this.contentPlacementOffset = placementOffset
        this.clipModifier = clipModifier
        this.clip = clip
        return state
    }

    override fun modifyIntrinsic(
        intrinsicSize: IntrinsicSize,
        intrinsicDimension: IntrinsicDimension,
        crossAxisSize: Dp,
        nodeIntrinsics: IntrinsicMeasureBlock,
    ): Dp {
        val startIndex = 0
        for (index in startIndex.coerceAtLeast(0) until modifiers.size) {
            val modifier = modifiers[index]
            if (modifier !is LayoutModifierNode) continue

            val scope = DelegateIntrinsicModifyIncomingScope(index, nodeIntrinsics, modifiers)
            return with(modifier) {
                if (intrinsicDimension == IntrinsicDimension.Width) {
                    if (intrinsicSize == IntrinsicSize.Min) {
                        scope.modifyMinIntrinsicWidth(crossAxisSize)
                    } else {
                        scope.modifyMaxIntrinsicWidth(crossAxisSize)
                    }
                } else {
                    if (intrinsicSize == IntrinsicSize.Min) {
                        scope.modifyMinIntrinsicHeight(crossAxisSize)
                    } else {
                        scope.modifyMaxIntrinsicHeight(crossAxisSize)
                    }
                }
            }
        }
        return crossAxisSize
    }

    private class DelegateIntrinsicModifyIncomingScope(
        val startIndex: Int,
        val measureNode: IntrinsicMeasureBlock,
        val modifiers: List<ModifierNode>,
    ) : IntrinsicModifyIncomingScope {

        private fun getNextNode(): Pair<Int, LayoutModifierNode>? {
            for (i in (startIndex + 1) until modifiers.size) {
                val modifier = modifiers[i]
                if (modifier !is LayoutModifierNode) continue
                return i to modifier
            }
            return null
        }

        private fun childIntrinsic(modify: LayoutModifierNode.(scope: IntrinsicModifyIncomingScope) -> Dp): Dp? {
            val nextModifier = getNextNode()
            if (nextModifier != null) {
                val scope = DelegateIntrinsicModifyIncomingScope(nextModifier.first, measureNode, modifiers)
                return with(nextModifier.second) {
                    modify(scope)
                }
            }
            return null
        }

        override fun childIntrinsicMinWidth(height: Dp): Dp {
            return childIntrinsic { scope ->
                scope.modifyMinIntrinsicWidth(height)
            } ?: measureNode(IntrinsicDimension.Width, IntrinsicSize.Min, height)
        }

        override fun childIntrinsicMinHeight(width: Dp): Dp {
            return childIntrinsic { scope ->
                scope.modifyMinIntrinsicHeight(width)
            } ?: measureNode(IntrinsicDimension.Height, IntrinsicSize.Min, width)
        }

        override fun childIntrinsicMaxWidth(height: Dp): Dp {
            return childIntrinsic { scope ->
                scope.modifyMaxIntrinsicWidth(height)
            } ?: measureNode(IntrinsicDimension.Width, IntrinsicSize.Max, height)
        }

        override fun childIntrinsicMaxHeight(width: Dp): Dp {
            return childIntrinsic { scope ->
                scope.modifyMaxIntrinsicHeight(width)
            } ?: measureNode(IntrinsicDimension.Height, IntrinsicSize.Max, width)
        }

    }

    override fun <T : ModifierNode> firstOfType(nodeType: KClass<T>): T? {
        return modifiers.firstOrNull { nodeType.isInstance(it) }?.let { nodeType.cast(it) }
    }

    override fun <T : ModifierNode> forEachOfType(nodeType: KClass<T>, block: (T) -> Unit) {
        for (modifier in modifiers) {
            if (nodeType.isInstance(modifier)) {
                block(nodeType.cast(modifier))
            }
        }
    }

    /**
     * Called when a node that owns this modifier stack is detached from the tree
     */
    fun onNodeDetach() {
        attached = false

        for (modifier in modifiers) {
            (modifier as? LifecycleAwareModifierNode)?.detach()
        }
    }

    /**
     * Called when a node that owns this modifier stack is attached to the tree
     */
    fun onNodeAttach(node: LayoutNode) {
        for (modifier in modifiers) {
            (modifier as? LifecycleAwareModifierNode)?.attach(node)
        }

        attached = true
    }

    fun onMeasureChange() {
        for (node in modifiers) {
            node.onMeasurementsChanged()
        }
    }

    fun onLayoutChange() {
        for (node in modifiers) {
            node.onLayoutChanged()
        }
    }

}

class SimpleModifierStackBuilder : ModifierStackBuilder {

    val stack = ArrayDeque<TypedModifier<*, *>>()
    override val data: List<TypedModifier<*, *>>
        get() = stack.toList()

    override fun push(modifier: TypedModifier<*, *>): ModifierStackBuilder {
        stack.add(modifier)
        return this
    }

    override fun <T : ModifierType<D, N>, D : ModifierData<N>, N : ModifierNode> push(
        type: ValueReference<ModifierType<*, *>, T>,
        modifier: D,
    ): ModifierStackBuilder {
        stack.add(TypedModifier(type.resolveOrThrow(), modifier))
        return this
    }

    /**
     * Structural equality on the modifier data: composition rebuilds the builder on every
     * recomposition, and the reusable node's update block compares it structurally (see
     * [androidx.compose.runtime.Updater.set]). Equal builders (same stable, remembered data)
     * therefore skip the modifier re-registration and keep the value sync stable.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SimpleModifierStackBuilder) return false
        return stack == other.stack
    }

    override fun hashCode(): Int {
        return stack.hashCode()
    }

}

