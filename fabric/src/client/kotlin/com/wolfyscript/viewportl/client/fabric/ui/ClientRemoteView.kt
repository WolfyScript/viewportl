package com.wolfyscript.viewportl.client.fabric.ui

import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.Scafall
import com.wolfyscript.viewportl.client.runtime.SnapshotValueSyncReceiver
import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.network.*
import com.wolfyscript.viewportl.runtime.*
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.kyori.adventure.platform.modcommon.impl.NonWrappingComponentSerializer
import net.minecraft.world.item.ItemStack
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.CoroutineContext

/**
 * The client-side [View].
 *
 * It does not run a Compose composition: the node tree is built locally from
 * payloads received from the server ([node registry][nodes]), then laid out on
 * the client thread (driven by the runtime's [frame clock][UIRuntime.frameClock]).
 *
 * The payloads are applied on the network thread (in the order the server sent
 * them); every mutation that affects the layout sets [requireLayout], which the
 * frame loop consumes on the client thread. The screen reads the laid-out tree
 * through [withTreeLock], which serializes tree access with the payload
 * application and the layout pass.
 *
 * Synced values are cached snapshot-backed (see [SnapshotValueSyncReceiver]): the
 * layout and draw-preparation passes observe the value states they read, and a
 * snapshot apply observer re-arms [requireLayout] / [requireDraw] when an
 * incoming [ValueUpdate] changes one of them (see [registerSnapshotApplyObserver]
 * and [handleValueUpdate]). This mirrors the invalidation of the server's
 * [ComposedView][com.wolfyscript.viewportl.runtime.ComposedView].
 */
class ClientRemoteView(
    override val runtime: UIRuntime,
    override val viewer: UUID,
    override val backend: ClientRemoteViewBackend,
    private val valueSyncReceiver: ValueSyncReceiver = SnapshotValueSyncReceiver(),
) : View, CoroutineScope, ValueSyncReceiver by valueSyncReceiver {

    override var root: LayoutNode = LayoutNode.create(this)

    private val nodes = ConcurrentHashMap<Long, LayoutNode>()

    private val treeLock = Any()

    @Volatile
    private var ready = false

    private var _properties: ViewProperties = DefaultViewProperties
    override val properties: ViewProperties
        get() = _properties

    private var cursor: ValueProvider<ItemStack> = SourceValueProvider { ItemStack.EMPTY }

    private val job = Job(runtime.coroutineContext[Job])
    override val coroutineContext: CoroutineContext = runtime.coroutineContext + job

    private val frameDriver: FrameDriver = ClientFrameDriver()

    @Volatile
    private var requireLayout = true

    @Volatile
    private var requireDraw = true

    /**
     * The value states read during the layout pass; changes to them trigger a new
     * layout pass (see [registerSnapshotApplyObserver]).
     */
    private val readStatesOnLayout: MutableSet<Any> = ConcurrentHashMap.newKeySet()
    private val readStatesOnLayoutObserver: (Any) -> Unit = readStatesOnLayout::add

    /**
     * The value states read during the draw-preparation pass; changes to them trigger a new
     * draw-preparation pass (see [registerSnapshotApplyObserver]).
     */
    private val readStatesOnDraw: MutableSet<Any> = ConcurrentHashMap.newKeySet()
    private val readStatesOnDrawObserver: (Any) -> Unit = readStatesOnDraw::add

    private val applyObserverHandle: ObserverHandle

    private val onDrawPreparedListeners: MutableSet<() -> Unit> = mutableSetOf()

    init {
        applyObserverHandle = registerSnapshotApplyObserver()
        frameDriver.start(runtime)
        startFrameListener()
    }

    // -----------------------------------------------------------------
    // Payload application (network thread)
    // -----------------------------------------------------------------

    /**
     * Replaces the whole composition with a new root node.
     */
    fun handleInit(nodeProps: LayoutNodeProperties) {
        // Start clean: drop codecs/values from any previous composition before the new tree is built.
        valueSyncReceiver.clear()
        synchronized(treeLock) {
            nodes.clear()
            root.clearChildren()
            val node = nodeProps.createLayoutNode(this)
            nodes[node.id] = node
            root = node
        }
        ready = true
        requireLayout = true
    }

    /**
     * Registers the content of a new (detached) node.
     */
    fun handleNewNode(nodeProps: LayoutNodeProperties) {
        val node = nodeProps.createLayoutNode(this)
        if (nodes.putIfAbsent(node.id, node) != null) {
            Scafall.get().logger.warn(
                "[ClientView@$viewer] Desync: new node payload for already-registered id {}",
                node.id
            )
        }
    }

    /**
     * Replaces the content of an already registered node in place,
     * keeping its position in the tree.
     */
    fun handleUpdateNode(nodeProps: LayoutNodeProperties) {
        val existing = nodes[nodeProps.nodeId]
        if (existing == null) {
            Scafall.get().logger.warn(
                "[ClientView@$viewer] Desync: update payload for unknown node id {}",
                nodeProps.nodeId
            )
            return
        }
        synchronized(treeLock) {
            existing.modifiers = SimpleModifierStackBuilder().apply {
                nodeProps.remoteModifiers.forEach { push(it) }
            }
            existing.measurePolicy = nodeProps.measurePolicy
        }
        requireLayout = true
    }

    /**
     * Inserts a known child into a known parent.
     */
    fun handleInsertNode(parentId: Long, index: Int, childId: Long) {
        val parent = nodes[parentId]
        val child = nodes[childId]
        if (parent == null || child == null) {
            Scafall.get().logger.warn(
                "[ClientView@$viewer] Desync: insert payload for unknown node (parent={}, child={})",
                parentId, childId
            )
            return
        }
        synchronized(treeLock) {
            parent.insertChildAt(index, child)
        }
        requireLayout = true
    }

    /**
     * Removes a range of children from a known parent.
     *
     * Note: removed node ids are intentionally NOT evicted from the registry.
     * A moved node arrives as a remove (from the old parent) followed by an insert
     * (into the new parent) using the same id, so evicting here would make the
     * follow-up insert look like a desync.
     */
    fun handleRemoveNodes(parentId: Long, index: Int, count: Int) {
        val parent = nodes[parentId]
        if (parent == null) {
            Scafall.get().logger.warn("[ClientView@$viewer] Desync: remove payload for unknown node id {}", parentId)
            return
        }
        synchronized(treeLock) {
            parent.removeChildrenAt(index, count)
        }
        requireLayout = true
    }

    /**
     * Moves a range of children within a known parent.
     */
    fun handleMoveNodes(parentId: Long, from: Int, to: Int, count: Int) {
        val parent = nodes[parentId]
        if (parent == null) {
            Scafall.get().logger.warn("[ClientView@$viewer] Desync: move payload for unknown node id {}", parentId)
            return
        }
        synchronized(treeLock) {
            parent.moveChildren(from, to, count)
        }
        requireLayout = true
    }

    /**
     * Clears the whole composition.
     */
    fun handleClear() {
        // Evict codecs + cached values so a reopened composition starts clean.
        valueSyncReceiver.clear()
        synchronized(treeLock) {
            nodes.clear()
            root.clearChildren()
            root = LayoutNode.create(this)
        }
        ready = false
        requireLayout = true
    }

    /**
     * Updates the synced view properties (dimensions, title and the cursor slot's uuid).
     */
    fun handleProperties(payload: CompositionViewProperties) {
        _properties = ViewProperties(
            inventoryType = _properties.inventoryType,
            dimensions = ViewProperties.Dimensions(Dp(payload.width), Dp(payload.height)),
            title = ViewProperties.Title(NonWrappingComponentSerializer.INSTANCE.deserialize(payload.title)),
        )
        cursor = payload.cursorSlot.resolveProvider(this)
        requireLayout = true
    }

    /**
     * The carried (cursor) stack of the server-authoritative interaction state, or `null` when
     * it has not been received (yet) or is empty. Read by the screen to draw it at the mouse
     * position (see [ViewportlClientUIScreen]).
     */
    fun cursorStack(): ItemStack? {
        return cursor.value
    }

    fun handleValueUpdate(payload: ValueUpdate) {
        valueSyncReceiver.updateValues(payload.refresh, payload.values)
        // Dispatch the writes of this batch, so the apply observer can decide whether the
        // layout or the draw-preparation pass must re-run (see registerSnapshotApplyObserver).
        Snapshot.sendApplyNotifications()
    }

    override fun <T : Any> resolveValueProvider(slot: SyncSlot<T>): ValueProvider<T> {
        return remoteValueProvider(slot.uuid, slot.valueType)
    }

    // -----------------------------------------------------------------
    // Frame loop (client thread)
    // -----------------------------------------------------------------

    /**
     * Consumes the frames of the runtime's [frame clock][UIRuntime.frameClock] and
     * runs a layout pass whenever the tree or its properties changed, followed by the
     * draw-preparation pass whenever its inputs changed. A layout always implies a
     * draw-preparation pass, since the cached draw bounds depend on the layout output.
     *
     * The frames are produced on the client thread (see [ClientFrameDriver]),
     * so the layout pass runs on the client thread as well.
     */
    private fun startFrameListener() {
        launch {
            do {
                runtime.frameClock.withFrameNanos { _ ->
                    if (ready && (requireLayout || requireDraw)) {
                        synchronized(treeLock) {
                            if (requireLayout) {
                                requireLayout = false
                                layout()
                                requireDraw = true
                            }
                            if (requireDraw) {
                                requireDraw = false
                                prepareDraw()
                            }
                        }
                    }
                }
            } while (job.isActive)
        }
    }

    /**
     * Registers an observer on the snapshot system that tracks value changes and determines
     * whether a layout pass or a draw-preparation pass is required.
     *
     * The client's cached values are snapshot-backed (see [SnapshotValueSyncReceiver]), so
     * incoming [ValueUpdate]s are snapshot writes and the states read during the passes are
     * recorded by [Snapshot.observe]. When a state that was read during the layout phase
     * changes, a full layout is triggered. When a state read during the draw-preparation
     * phase changes (and no layout is already required), only the draw-preparation pass is
     * triggered. This mirrors the server's invalidation in
     * [ComposedView][com.wolfyscript.viewportl.runtime.ComposedView].
     *
     * @return The [ObserverHandle] used to remove the registered observer
     */
    private fun registerSnapshotApplyObserver(): ObserverHandle {
        return Snapshot.registerApplyObserver { changed, _ ->
            if (!requireLayout) {
                var hasRequiredDraw = requireDraw
                for (state in changed) {
                    if (state in readStatesOnLayout) {
                        requireLayout = true
                        break
                    }
                    if (hasRequiredDraw) {
                        break
                    }
                    if (state in readStatesOnDraw) {
                        requireDraw = true
                        hasRequiredDraw = true
                    }
                }
            }
        }
    }

    /**
     * Performs the layout pass and observes any value states accessed during it, so that
     * changes to them re-run the layout (see [registerSnapshotApplyObserver]).
     */
    private fun layout() {
        readStatesOnLayout.clear()
        Snapshot.observe(readObserver = readStatesOnLayoutObserver) {
            try {
                measureAndPlace()
            } catch (e: Exception) {
                Scafall.get().logger.error("[ClientView@$viewer] Error during layout", e)
                readStatesOnLayout.clear()
            }
        }
    }

    /**
     * Runs the draw-preparation pass and observes any value states accessed during it, so that
     * changes to them re-run the draw preparation (see [registerSnapshotApplyObserver]).
     */
    private fun prepareDraw() {
        readStatesOnDraw.clear()
        Snapshot.observe(readObserver = readStatesOnDrawObserver) {
            try {
                prepareDrawTree(root)
            } catch (e: Exception) {
                Scafall.get().logger.error("[ClientView@$viewer] Error during draw preparation", e)
                readStatesOnDraw.clear()
            }
        }

        onDrawPreparedListeners.forEach { it() }
    }

    /**
     * Measures the root node and places it. This recursively measures and then
     * places all the child nodes.
     */
    private fun measureAndPlace() {
        val rootConstraints = Constraints(Dp.Zero, properties.dimensions.width, Dp.Zero, properties.dimensions.height)
        root.arranger.remeasure(rootConstraints)
        root.arranger.placeNoOffset(Dp.Zero, Dp.Zero)
    }

    /**
     * Runs [block] with exclusive access to the node tree.
     *
     * Used by the screen to read the laid-out tree, serialized against the
     * payload application (network thread) and the layout pass (client thread).
     */
    fun <T> withTreeLock(block: () -> T): T {
        return synchronized(treeLock, block)
    }

    override fun open() {
        // The view is driven by payloads; there is no local composition to start.
    }

    override fun close() {
        handleClear()
        applyObserverHandle.dispose()
        onDrawPreparedListeners.clear()
        job.cancel()
    }

    fun handleCompositionComplete(payload: CompositionComplete) {
        for (instruction in payload.instructions) {
            when (instruction) {
                is CompositionNewNode -> handleNewNode(instruction.node)
                is CompositionInsertNode -> handleInsertNode(
                    instruction.parentNode,
                    instruction.index,
                    instruction.childId
                )

                is CompositionMoveNodes -> handleMoveNodes(
                    instruction.currentNode,
                    instruction.from,
                    instruction.to,
                    instruction.count
                )

                is CompositionRemoveNodes -> handleRemoveNodes(
                    instruction.currentNode,
                    instruction.index,
                    instruction.count
                )
            }
        }
    }

    fun handleCompositionBegin() {

    }

    fun onDrawPrepared(callback: () -> Unit) {
        onDrawPreparedListeners.add(callback)
    }

}
