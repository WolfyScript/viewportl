package com.wolfyscript.viewportl.runtime

import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Drives the frames of a runtime's [frame clock][UIRuntime.frameClock].
 *
 * Implementations own both the frame cadence and the thread the frames are produced on:
 * - Server runtimes pulse the clock on a fixed period ([PulseFrameDriver]),
 * - Client runtimes are driven by the client tick and must run on the client thread
 *   ([ClientFrameDriver] in the fabric client module).
 */
interface FrameDriver {

    /**
     * Starts driving frames for the given [runtime].
     */
    fun start(runtime: UIRuntime)

}

/**
 * Pulses the runtime's [frame clock][UIRuntime.frameClock] every [periodMillis] milliseconds
 * for the lifetime of the runtime.
 *
 * Frames are skipped while the runtime has no views or while its
 * [interaction handler][ServerInventoryViewBackend.interactionHandler] is busy, so no work is
 * scheduled for idle or busy runtimes.
 *
 * This runs on the runtime's coroutine context; implementations that need to
 * write to platform state must hop to the required thread themselves.
 */
class PulseFrameDriver(
    private val periodMillis: Long = 50L,
) : FrameDriver {

    override fun start(runtime: UIRuntime) {
        runtime.launch {
            while (isActive) {
                delay(periodMillis.milliseconds)
                if (runtime.views.isEmpty()) {
                    continue
                }
                if (runtime.views.any {
                        val backend = it.value.backend
                        backend is ServerInventoryViewBackend && backend.interactionHandler.isBusy
                    }) {
                    continue
                }
                runtime.frameClock.sendFrame(System.nanoTime())
            }
        }
    }

}
