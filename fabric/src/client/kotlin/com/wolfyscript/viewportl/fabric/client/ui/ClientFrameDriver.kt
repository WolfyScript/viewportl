package com.wolfyscript.viewportl.fabric.client.ui

import com.wolfyscript.viewportl.runtime.CompositionRuntime
import com.wolfyscript.viewportl.runtime.FrameDriver
import com.wolfyscript.viewportl.runtime.UIRuntime
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.gui.components.events.GuiEventListener

/**
 * Drives the runtime's [frame clock][com.wolfyscript.viewportl.runtime.UIRuntime.frameClock]
 * from the client tick, once per tick, on the client thread.
 *
 * Frames are skipped while the runtime has no views, so no work is scheduled for
 * idle runtimes. The registration stays alive after the runtime is closed, but is
 * then a cheap no-op (the runtime's views are empty by then).
 */
class ClientFrameDriver : FrameDriver {

    override fun start(runtime: UIRuntime) {
        ClientTickEvents.START_CLIENT_TICK.register {
            if (runtime.views.isEmpty()) {
                return@register
            }
            runtime.frameClock.sendFrame(System.nanoTime())
        }
    }

}
