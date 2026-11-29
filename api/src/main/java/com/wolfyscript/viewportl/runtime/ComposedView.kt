package com.wolfyscript.viewportl.runtime

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import com.wolfyscript.scafall.ScafallProvider
import com.wolfyscript.scafall.adventure.vanilla
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.viewportl.foundation.MeasurePolicies
import com.wolfyscript.viewportl.gui.input.TextInputCallback
import com.wolfyscript.viewportl.gui.input.TextInputTabCompleteCallback
import com.wolfyscript.viewportl.gui.model.LocalStoreOwner
import com.wolfyscript.viewportl.gui.model.LocalView
import com.wolfyscript.viewportl.gui.rendering.Renderer
import com.wolfyscript.viewportl.network.ComposePayloadSender
import com.wolfyscript.viewportl.network.CompositionInit
import com.wolfyscript.viewportl.network.CompositionViewProperties
import com.wolfyscript.viewportl.network.OpenCustomUI
import com.wolfyscript.viewportl.ui.*
import com.wolfyscript.viewportl.ui.layout.Constraints
import com.wolfyscript.viewportl.ui.layout.Dp
import com.wolfyscript.viewportl.ui.layout.slots
import com.wolfyscript.viewportl.ui.measurement.RootMeasurePolicy
import com.wolfyscript.viewportl.ui.measurement.createTypedMeasurePolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import net.minecraft.network.chat.Component
import java.util.*
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.CoroutineContext

val DefaultViewProperties = ViewProperties(
    type = ViewProperties.Type(InventoryViewType.CHEST),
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
    override val root: LayoutNode = LayoutNode().apply {
        measurePolicy = MeasurePolicies.root.resolveOrThrow().createTypedMeasurePolicy(RootMeasurePolicy)
    }
    private val recomposer = Recomposer(coroutineContext)
    val compositeApplier = backend.nodeApplierSupplier(root, runtime, viewer)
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

    // Remote sync (views of type CUSTOM are synced to their viewer instead of rendered locally)
    private var sync: CompositionSync? = null

    @Volatile
    private var pendingSync = false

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
     * Updates the remote sync state based on the view's current [properties].
     *
     * Activation is deferred to a quiescent point between apply batches (see
     * [tryActivateSync]), because the view's properties are set during composition.
     */
    private fun updateSync() {
        val wantsSync = backend is ServerComposeViewBackend
        if (wantsSync && sync == null) {
            pendingSync = true
        } else if (!wantsSync) {
            sync?.deactivate()
            sync = null
        }
    }

    @Synchronized
    private fun tryActivateSync() {
//        if (!pendingSync || sync != null) {
//            return
//        }
//        pendingSync = false
//        try {
//            val newSync = CompositionSync(this, compositeApplier)
//            newSync.activate()
//            sync = newSync
//        } catch (e: Exception) {
//            // The composition may have been in the middle of an apply batch on another
//            // thread; retry on the next safe point
//            ScafallProvider.get().logger.warn("[View@$viewer] Failed to activate composition sync, retrying", e)
//            pendingSync = true
//        }
    }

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
            type = override?.type ?: DefaultViewProperties.type,
            dimensions = override?.dimensions ?: DefaultViewProperties.dimensions,
            title = override?.title ?: DefaultViewProperties.title,
        )
        updateSync()
        // Relay the new properties to the viewer (no-op when no sync is active yet;
        // activation sends the properties itself)
        ComposePayloadSender.send(
            viewer,
            CompositionViewProperties(
                runtime.id,
                properties.dimensions.width.value,
                properties.dimensions.height.value,
                properties.title.component?.vanilla() ?: Component.empty(),
            )
        )
    }

    /**
     * Starts the recomposer, which runs until the composition is disposed.
     */
    private fun startRecomposerImmediate() {
        launch {
            recomposer.runRecomposeAndApplyChanges()
            ScafallProvider.get().logger.info("[View@$viewer] Stop recomposition")
        }
    }

    /**
     * Consumes the frames of the [runtimeClock] and drives the composition, layout and render passes:
     * - [compositionClock][compositionClock] receives the frame so that the composition can advance,
     * - a layout pass runs when [requireLayout] is set,
     * - a render pass runs when [requireDraw] is set and a [ServerInventoryViewBackend.renderer] is available.
     */
    private fun startFrameListenerImmediate() {
        launch {
            do {
                runtimeClock.withFrameNanos { nanos ->
                    compositionClock.sendFrame(nanos)

                    // A quiescent point to activate a pending sync (the properties are
                    // settled by then; the next apply batch, if any, starts afterwards)
                    tryActivateSync()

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
            ScafallProvider.get().logger.info("[View@$viewer] Stop frame listener")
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
    protected fun registerSnapshotApplyObserver(): ObserverHandle {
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
     * Performs the layout of the composition and observes any accessed states.
     */
    private fun layout() {
        requireLayout = false

        readStatesOnLayout.clear()
        Snapshot.observe(readObserver = readStatesOnLayoutObserver) {
            try {
                measureAndPlace()
            } catch (e: Exception) {
                ScafallProvider.get().logger.error("[View@$viewer] Error during layout", e)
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
                ScafallProvider.get().logger.error(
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
        ComposePayloadSender.send(viewer, CompositionInit(runtime.id, root))
        composition.setContent {
            CompositionLocalProvider(
                LocalStoreOwner provides runtime,
                LocalView provides this,
                content = backend.content
            )
        }
        updateSync()
        requireLayout = true
        requireDraw = true
        ComposePayloadSender.send(viewer, OpenCustomUI(runtime.id))
    }

    override fun close() {
        backend.onDispose(runtime, this)
        sync?.deactivate()
        sync = null
        composition.dispose()
        recomposer.close()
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
