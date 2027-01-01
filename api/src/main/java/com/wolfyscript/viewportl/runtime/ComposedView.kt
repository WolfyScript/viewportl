package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.Scafall
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.MeasurePolicies
import com.wolfyscript.viewportl.gui.input.TextInputCallback
import com.wolfyscript.viewportl.gui.input.TextInputTabCompleteCallback
import com.wolfyscript.viewportl.gui.model.LocalStoreOwner
import com.wolfyscript.viewportl.gui.model.LocalView
import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CompositionViewProperties
import com.wolfyscript.viewportl.network.OpenCustomUI
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.runtime.slot.ViewportlUIMenu
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.measurement.RootMeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import com.wolfyscript.viewportl.ui.modifier.ClickableModifier
import com.wolfyscript.viewportl.ui.modifier.ScrollModifierNode
import com.wolfyscript.viewportl.ui.modifier.SliderModifierNode
import com.wolfyscript.viewportl.ui.modifier.SlotInputModifierNode
import com.wolfyscript.viewportl.ui.modifier.TextInputModifier
import com.wolfyscript.viewportl.ui.modifier.TextInputModifierNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import java.util.*
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

val DefaultViewProperties = ViewProperties(
    inventoryType = ViewProperties.Type(InventoryViewType.CHEST),
    dimensions = ViewProperties.Dimensions(9.slots, 6.slots),
    title = ViewProperties.Title(null),
)

/**
 * The common implementation of [View] for views that run a local Compose composition.
 *
 * It owns the [Recomposer] and [Composition] that build the [node tree][root],
 * the layout/draw scheduling driven by the runtime's frame clock, and the
 * property stack maintained by [viewProperties][com.wolfyscript.viewportl.ui.viewProperties].
 *
 * Platform specific behaviour is attached instead of subclassed:
 * - Slot input and node content changes are exposed through the
 *   [SlotInputTarget] and [NodeChangeTarget] interfaces, so that capabilities
 *   like remote sync can be attached without widening [View].
 */
class ComposedView(
    override val runtime: CompositionRuntime,
    override val viewer: UUID,
    override val backend: ComposingViewBackend,
) : View, SlotInputTarget, NodeChangeTarget, ViewPropertyOverrider, CoroutineScope {

    val runtimeClock: MonotonicFrameClock = runtime.coroutineContext[MonotonicFrameClock]
        ?: throw IllegalStateException("Requires an external MonotonicFrameClock in the coroutine context!")

    // Coroutine setup
    private val job = Job(runtime.coroutineContext[Job])
    private val compositionClock = BroadcastFrameClock {}
    override val coroutineContext: CoroutineContext = runtime.coroutineContext + compositionClock + job

    // Composition
    override val root: LayoutNode = LayoutNode(this, valueSyncHolder = NodeValueSyncHolder()).apply {
        measurePolicy = MeasurePolicies.root.resolveOrThrow().createTypedMeasurePolicy(RootMeasurePolicy)
    }
    private val recomposer = Recomposer(coroutineContext)
    val compositeApplier = backend.nodeApplierSupplier(root, this)
    private val composition = Composition(
        applier = compositeApplier,
        parent = recomposer
    )

    // State
    private val keyedPropertyStack: MutableMap<Key, ViewPropertiesOverride> = mutableMapOf()
    private var _properties: ViewProperties = DefaultViewProperties
    override val properties: ViewProperties
        get() = _properties

    override var onTextInput: TextInputCallback? = null
    override var onTextInputTabComplete: TextInputTabCompleteCallback? = null

    val valueSync: ValueProviderSyncIndex = ValueProviderSyncIndex(this)

    /**
     * The server carried stack: the stack "held" by the player's mouse
     * while interacting with item slots. Slot interactions read and write it (see
     * [handleSlotInteraction]); it is synced to clients as a normal value under [cursorSlot]'s
     * uuid, so they can draw it at the mouse position.
     */
    private val cursorStackState = mutableStateOf(ItemStack.EMPTY)
    private val cursorSource = SourceValueProvider { cursorStackState.value }
    val cursorSlot: SyncSlot<ItemStack> = SyncSlot.local(ValueTypes.OPTIONAL_STACK, cursorSource)
    private val cursorSyncHandle: ValueProviderSyncIndex.Handle = valueSync.register(cursorSlot) ?: throw IllegalStateException("No handle for $cursorSlot")

    // Node content change observers (e.g. remote sync)
    private val nodeChangeObservers = mutableListOf<NodeChangeTarget>()

    private var requireLayout = true
    private var requireDraw = true

    private val readStatesOnLayout = mutableSetOf<Any>()
    private val readStatesOnLayoutObserver: (Any) -> Unit = readStatesOnLayout::add
    private val readStatesOnDraw = mutableSetOf<Any>()
    private val readStatesOnDrawObserver: (Any) -> Unit = readStatesOnDraw::add

    private val applyObserverHandle: ObserverHandle

    init {
        backend.onInit(runtime, this)
        GlobalSnapshotManager().ensureStarted(this)
        applyObserverHandle = registerSnapshotApplyObserver()
        startRecomposerImmediate()
        startFrameListenerImmediate()
    }

    /**
     * Registers an observer that is notified when the content of a [node] (its measure policy or modifiers)
     * has changed during composition.
     *
     * Used by components that sync the composition to remote viewers.
     */
    fun addNodeChangeObserver(observer: NodeChangeTarget) {
        nodeChangeObservers.add(observer)
    }

    fun removeNodeChangeObserver(observer: NodeChangeTarget) {
        nodeChangeObservers.remove(observer)
    }

    /**
     * Resolves an
     * [InvokeInteraction][com.wolfyscript.viewportl.network.InvokeInteraction]
     * payload against the current model tree and invokes the clicked clickable's
     * callback.
     *
     * Resolution always walks the live model tree (serialized against the
     * recomposer's apply batches via [compositeApplier]), so a node that has been
     * removed, moved or updated can no longer trigger its former callback. No
     * registry of interaction links is kept.
     *
     * The callback is invoked outside the tree lock, so a callback that re-enters
     * the composition (e.g. by writing observed state) cannot deadlock against an
     * in-flight apply batch.
     *
     * @param nodeId the id of the clicked node
     * @param clickableIndex the index of the clicked
     *        [clickable][com.wolfyscript.viewportl.ui.modifier.ClickableModifier] within the
     *        node's modifier stack (counting only clickable modifiers, in stack order)
     * @param x the x coordinate of the interaction (layout units), ignored for now
     * @param y the y coordinate of the interaction (layout units), ignored for now
     */
    fun handleInteraction(nodeId: Long, clickableIndex: Int, x: Int, y: Int) {
        val callback = compositeApplier.withTreeLock {
            findNode(nodeId)?.clickableModifiers?.getOrNull(clickableIndex)?.interactionCallback
        }
        callback?.invoke()
    }

    /**
     * Applies a scroll input (see [InvokeScroll][com.wolfyscript.viewportl.network.InvokeScroll])
     * to the [scroll modifier][com.wolfyscript.viewportl.ui.modifier.ScrollModifier] of the
     * node with the given [nodeId], writing the clamped offset to the synced state so it is
     * sent back to all viewers via `ValueUpdate`.
     *
     * Resolution walks the live model tree like [handleInteraction], so a node that has been
     * removed or updated can no longer receive scroll input. The write happens outside the
     * tree lock, like the interaction callback.
     *
     * Note: scroll input is a custom-UI (client screen) feature; inventory-based UIs do not
     * route scroll events here.
     */
    fun handleScroll(nodeId: Long, amount: Float) {
        val scrollNode = compositeApplier.withTreeLock {
            findNode(nodeId)?.modifierStack?.firstOfType(ScrollModifierNode::class)
        }
        scrollNode?.scrollBy(amount)
    }

    /**
     * Applies the updated text (see [InvokeTextInput][com.wolfyscript.viewportl.network.InvokeTextInput])
     * to the [text-input modifier][com.wolfyscript.viewportl.ui.modifier.TextInputModifier] of the
     * node with the given [nodeId].
     *
     * @param op one of the `OP_*` constants of
     *        [TextInputModifier][com.wolfyscript.viewportl.ui.modifier.TextInputModifier]'s companion
     * @param data the updated text
     */
    fun handleTextInput(nodeId: Long, op: Int, data: String) {
        val textNode = compositeApplier.withTreeLock {
            findNode(nodeId)?.modifierStack?.firstOfType(TextInputModifierNode::class)
        } ?: return
        if (op == TextInputModifier.OP_SET_FOCUS || op == TextInputModifier.OP_CLEAR_FOCUS) {
            textNode.setFocus(op == TextInputModifier.OP_SET_FOCUS)
        } else {
            textNode.applyEdit(op, data)
        }
    }

    /**
     * Applies a drag input (see [InvokeDrag][com.wolfyscript.viewportl.network.InvokeDrag]) to the
     * [slider modifier][com.wolfyscript.viewportl.ui.modifier.SliderModifier] of the node with the
     * given [nodeId].
     *
     * Note: drag input is a custom-UI (client screen) feature; inventory-based UIs do not route
     * drag events here.
     */
    fun handleDrag(nodeId: Long, x: Float) {
        val hit = compositeApplier.withTreeLock {
            val node = findNode(nodeId) ?: return@withTreeLock null
            val sliderNode = node.modifierStack.firstOfType(SliderModifierNode::class) ?: return@withTreeLock null
            Triple(node, sliderNode, node.arranger.width.value)
        }
        hit?.second?.dragTo(x, hit.third)
    }

    private fun collectSlotInputs(node: Node, out: MutableList<Pair<LayoutNode, SlotInputModifierNode>>) {
        val slotNodes = node.modifierStack.modifiers.filterIsInstance<SlotInputModifierNode>()
        for (slotNode in slotNodes) {
            out.add((node as LayoutNode) to slotNode)
        }
        node.forEachChild { child ->
            collectSlotInputs(child, out)
        }
    }

    /**
     * Finds the node with the given [nodeId] in the model tree, or `null` when it is
     * not part of the tree anymore (or never was).
     */
    private fun findNode(nodeId: Long, node: LayoutNode = root): LayoutNode? {
        if (node.id == nodeId) {
            return node
        }
        for (child in node.children) {
            findNode(nodeId, child)?.let { return it }
        }
        return null
    }

    /**
     * The [ClickableModifier]s of this node, in the order they appear in the
     * modifier stack.
     *
     * The same ordering is used by the client to derive the [clickableIndex] it
     * reports in [InvokeInteraction][com.wolfyscript.viewportl.network.InvokeInteraction].
     */
    private val LayoutNode.clickableModifiers: List<ClickableModifier>
        get() = modifiers.data.mapNotNull { it.value as? ClickableModifier }

    override fun onNodeContentChanged(node: LayoutNode) {
        for (observer in nodeChangeObservers) {
            observer.onNodeContentChanged(node)
        }
    }

    override fun overrideProperties(key: Key, properties: ViewPropertiesOverride) {
        if (keyedPropertyStack.containsKey(key)) {
            error("An override with the key $key already exists!")
        }
        keyedPropertyStack[key] = properties
        updateProperties()
    }

    override fun removePropertiesOverride(key: Key) {
        keyedPropertyStack.remove(key)
        updateProperties()
    }

    private fun updateProperties() {
        var override: ViewPropertiesOverride? = null
        for (value in keyedPropertyStack.values) {
            override = value.override(override)
        }
        _properties = ViewProperties(
            inventoryType = override?.type ?: DefaultViewProperties.inventoryType,
            dimensions = override?.dimensions ?: DefaultViewProperties.dimensions,
            title = override?.title ?: DefaultViewProperties.title,
        )
        // Relay the new properties to the viewer (no-op when no sync is active yet;
        // activation sends the properties itself)
        sendViewProperties()
    }

    /**
     * Relays the current view properties to the viewer, including the uuid of the carried
     * (cursor) value slot, so the client can register the cursor's [ItemStack] codec for it
     * (see [CompositionViewProperties]).
     */
    fun sendViewProperties() {
        ComposePayloadSender.send(
            viewer,
            CompositionViewProperties(
                runtime.id,
                properties.dimensions.width.value,
                properties.dimensions.height.value,
                properties.title.component?.vanilla() ?: Component.empty(),
                cursorSlot,
            )
        )
    }

    /**
     * Starts the recomposer, which runs until the composition is disposed.
     */
    private fun startRecomposerImmediate() {
        launch {
            recomposer.runRecomposeAndApplyChanges()
            Scafall.get().logger.info("[View@$viewer] Stop recomposition")
        }
    }

    /**
     * Consumes the frames of the [runtimeClock] and drives the composition, layout and render passes:
     * - runs every server tick
     * - [compositionClock][compositionClock] receives the frame so that the composition can advance,
     * - a layout pass runs when [requireLayout] is set,
     * - a render pass runs when [requireDraw] is set and a [ServerInventoryViewBackend.renderer] is available.
     */
    private fun startFrameListenerImmediate() {
        launch {
            do {
                runtimeClock.withFrameNanos { nanos ->
                    compositionClock.sendFrame(nanos)

                    if (valueSync.requiresSync()) {
                        valueSync.syncValuesWithReceiver(viewer)
                    }

                    if (requireLayout) {
                        layout()
                    }
                    if (requireDraw) {
                        if (backend is ServerInventoryViewBackend) {
                            backend.renderer.let { renderer ->
                                requireDraw = false
                                render(renderer)
                            }
                        }
                    }
                }
            } while (job.isActive)
            Scafall.get().logger.info("[View@$viewer] Stop frame listener")
        }
    }

    /**
     * Registers an observer on the composition snapshot that tracks state changes
     * and determines whether a layout pass or a draw pass is required.
     *
     * When a state that was read during the layout phase changes, a full layout
     * is triggered. When a state read during the draw phase changes (and no layout
     * is already required), only a draw is triggered.
     *
     * @return The [ObserverHandle] used to remove the registered observer
     */
    private fun registerSnapshotApplyObserver(): ObserverHandle {
        return Snapshot.registerApplyObserver { changed, _ ->
            valueSync.onStateChange(changed)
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

    fun <T : Any> getValueDuringPhase(provider: ValueProvider<T>, phase: ValuePhase): T {
        if (provider !is SourceValueProvider<T>) {
            throw IllegalArgumentException("Provider must be of type SourceValueProvider!")
        }

        val observer = when (phase) {
            ValuePhase.LAYOUT -> readStatesOnLayoutObserver
            ValuePhase.RENDER -> readStatesOnDrawObserver
            else -> null
        }
        if (observer == null) {
            return provider.supplier()
        }

        val result = Snapshot.observe(readObserver = observer) {
            provider.supplier()
        }

        return result
    }

    /**
     * Performs the layout of the composition and observes any accessed states.
     */
    private fun layout() {
        requireLayout = false

        readStatesOnLayout.clear()
        Snapshot.observe(readObserver = readStatesOnLayoutObserver) {
            try {
                measureAndPlace()
            } catch (e: Exception) {
                Scafall.get().logger.error("[View@$viewer] Error during layout", e)
                readStatesOnLayout.clear()
            }
        }
    }

    /**
     * Renders the composition and observes any accessed states that may cause it to be invalidated.
     */
    private fun render(renderer: Renderer<*>) {
        requireDraw = false

        readStatesOnDraw.clear()
        Snapshot.observe(readObserver = readStatesOnDrawObserver) {
            try {
                renderer.render(this, root)
            } catch (e: Exception) {
                Scafall.get().logger.error(
                    "[View@$viewer] Error during render (renderer: $renderer)",
                    e
                )
            }
        }
    }

    /**
     * Measures the root node and places it. This is recursively measures and then places all the child nodes.
     */
    private fun measureAndPlace() {
        val rootConstraints = Constraints(Dp.Zero, properties.dimensions.width, Dp.Zero, properties.dimensions.height)
        root.arranger.remeasure(rootConstraints)
        root.arranger.layout()
    }

    override fun open() {
        backend.onOpen(runtime, this)
        compositeApplier.sync?.activate()
        composition.setContent {
            CompositionLocalProvider(
                LocalStoreOwner provides runtime,
                LocalView provides this,
                content = backend.content
            )
        }
        requireLayout = true
        requireDraw = true
        ComposePayloadSender.send(viewer, OpenCustomUI(runtime.id))
        Scafall.get().server?.minecraftServer?.playerList
                ?.getPlayer(viewer)?.openMenu(ViewportlUIMenu.PROVIDER)
        Scafall.get().server?.minecraftServer?.playerList?.getPlayer(viewer)?.containerMenu?.let { container ->
            if (container is ViewportlUIMenu) {
                val nodes = mutableListOf< Pair< LayoutNode, SlotInputModifierNode>>()
                collectSlotInputs(root, nodes)
                container.setSlotNodes(nodes)
            }
        }
    }

    @Synchronized
    override fun close() {
        // First: the sync index refuses to send anything anymore, so a late frame tick of
        // this view cannot emit a stale refresh packet for the (reused) runtime id
        valueSync.dispose()
        // No late batch-end hook may reactivate the sync
        backend.onDispose(runtime, this)
        applyObserverHandle.dispose()
        compositeApplier.sync?.deactivate()
        composition.dispose()
        recomposer.close()
        // Drop the carried (cursor) stack and its sync registration
        cursorStackState.value = ItemStack.EMPTY
        cursorSyncHandle.dispose()
        // Last: terminate the frame listener and the recomposer loop
        job.cancel()
    }

    override fun <T : Any> resolveValueProvider(slot: SyncSlot<T>): ValueProvider<T> {
        return slot.source ?: throw IllegalStateException("No source provider for sync value ${slot.uuid}")
    }

}

/**
 * Manages the lifecycle of global snapshot write notifications.
 *
 * Ensures that the snapshot notification pipeline is initialized exactly once for the application lifetime.
 * When started, it registers a global write observer that detects write operations and, upon detection,
 * dispatches apply notifications through a coroutine running in the provided [CoroutineScope].
 *
 * The internal signalling mechanism uses a single-capacity channel combined with atomic flags to
 * deduplicate notifications: only one pending notification is queued at a time, preventing redundant
 * work when multiple writes occur before the previous notification has been processed.
 *
 * @see Snapshot.sendApplyNotifications
 * @see Snapshot.registerGlobalWriteObserver
 */
@OptIn(ExperimentalAtomicApi::class)
internal class GlobalSnapshotManager {
    private val started = AtomicBoolean(false)
    private val sent = AtomicBoolean(false)

    fun ensureStarted(scope: CoroutineScope) {
        if (started.compareAndSet(expectedValue = false, newValue = true)) {
            val channel = Channel<Unit>(1)
            scope.launch {
                channel.consumeEach {
                    sent.store(false)
                    Snapshot.sendApplyNotifications()
                }
            }
            Snapshot.registerGlobalWriteObserver {
                if (sent.compareAndSet(expectedValue = false, newValue = true)) {
                    channel.trySend(Unit)
                }
            }
        }
    }
}
