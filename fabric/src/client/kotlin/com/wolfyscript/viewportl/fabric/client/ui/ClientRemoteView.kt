package com.wolfyscript.viewportl.fabric.client.ui

import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.viewportl.client.runtime.SimpleValueSyncReceiver
import com.wolfyscript.viewportl.client.runtime.ValueSyncReceiver
import com.wolfyscript.viewportl.network.CompositionViewProperties
import com.wolfyscript.viewportl.network.LayoutNodeProperties
import com.wolfyscript.viewportl.network.ValueUpdate
import com.wolfyscript.viewportl.network.createLayoutNode
import com.wolfyscript.viewportl.runtime.ClientRemoteViewBackend
import com.wolfyscript.viewportl.runtime.DefaultViewProperties
import com.wolfyscript.viewportl.runtime.FrameDriver
import com.wolfyscript.viewportl.runtime.UIRuntime
import com.wolfyscript.viewportl.runtime.View
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SimpleModifierStackBuilder
import com.wolfyscript.viewportl.ui.ViewProperties
import com.wolfyscript.viewportl.ui.prepareDrawTree
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.kyori.adventure.platform.modcommon.impl.NonWrappingComponentSerializer
import net.minecraft.client.Minecraft
import net.minecraft.core.RegistryAccess
import java.util.UUID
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
 */
class ClientRemoteView(
    override val runtime: UIRuntime,
    override val viewer: UUID,
    override val backend: ClientRemoteViewBackend,
    private val valueSyncReceiver: ValueSyncReceiver = SimpleValueSyncReceiver(
        // Codecs that need registry access (e.g. some item components) decode against the client's
        // registry access; fall back to an empty one only if no connection is available (unreachable
        // while receiving value payloads).
        Minecraft.getInstance().connection?.registryAccess() ?: RegistryAccess.EMPTY
    )
) : View, CoroutineScope, ValueSyncReceiver by valueSyncReceiver {

    override var root: LayoutNode = LayoutNode.create(this)

    private val nodes = ConcurrentHashMap<Long, LayoutNode>()

    private val treeLock = Any()

    @Volatile
    private var ready = false

    private var _properties: ViewProperties = DefaultViewProperties
    override val properties: ViewProperties
        get() = _properties

    private val job = Job(runtime.coroutineContext[Job])
    override val coroutineContext: CoroutineContext = runtime.coroutineContext + job

    private val frameDriver: FrameDriver = ClientFrameDriver()

    @Volatile
    private var requireLayout = true


    init {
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
            ScafallProvider.get().logger.warn("[ClientView@$viewer] Desync: new node payload for already-registered id {}", node.id)
        }
    }

    /**
     * Replaces the content of an already registered node in place,
     * keeping its position in the tree.
     */
    fun handleUpdateNode(nodeProps: LayoutNodeProperties) {
        val existing = nodes[nodeProps.nodeId]
        if (existing == null) {
            ScafallProvider.get().logger.warn("[ClientView@$viewer] Desync: update payload for unknown node id {}", nodeProps.nodeId)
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
            ScafallProvider.get().logger.warn(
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
            ScafallProvider.get().logger.warn("[ClientView@$viewer] Desync: remove payload for unknown node id {}", parentId)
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
            ScafallProvider.get().logger.warn("[ClientView@$viewer] Desync: move payload for unknown node id {}", parentId)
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
     * Updates the synced view properties (dimensions and title).
     */
    fun handleProperties(payload: CompositionViewProperties) {
        _properties = ViewProperties(
            inventoryType = _properties.inventoryType,
            dimensions = ViewProperties.Dimensions(Dp(payload.width), Dp(payload.height)),
            title = ViewProperties.Title(NonWrappingComponentSerializer.INSTANCE.deserialize(payload.title)),
        )
        requireLayout = true
    }

    fun handleValueUpdate(payload: ValueUpdate) {
        valueSyncReceiver.updateValues(payload.refresh, payload.values)
    }

    // -----------------------------------------------------------------
    // Frame loop (client thread)
    // -----------------------------------------------------------------

    /**
     * Consumes the frames of the runtime's [frame clock][UIRuntime.frameClock] and
     * runs a layout pass whenever the tree or its properties changed.
     *
     * The frames are produced on the client thread (see [ClientFrameDriver]),
     * so the layout pass runs on the client thread as well.
     */
    private fun startFrameListener() {
        launch {
            do {
                runtime.frameClock.withFrameNanos { _ ->
                    if (ready && requireLayout) {
                        synchronized(treeLock) {
                            requireLayout = false
                            try {
                                measureAndPlace()
                            } catch (e: Exception) {
                                ScafallProvider.get().logger.error("[ClientView@$viewer] Error during layout", e)
                            }
                        }
                    }
                }
            } while (job.isActive)
        }
    }

    /**
     * Measures the root node and places it. This recursively measures and then
     * places all the child nodes. Afterwards the draw-preparation pass caches the
     * viewport-space geometry used by the client screen for drawing.
     */
    private fun measureAndPlace() {
        val rootConstraints = Constraints(Dp.Zero, properties.dimensions.width, Dp.Zero, properties.dimensions.height)
        root.arranger.remeasure(rootConstraints)
        root.arranger.placeNoOffset(Dp.Zero, Dp.Zero)
        prepareDrawTree(root)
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
        job.cancel()
    }

    fun handleCompositionComplete() {

    }

    fun handleCompositionBegin() {

    }

}
