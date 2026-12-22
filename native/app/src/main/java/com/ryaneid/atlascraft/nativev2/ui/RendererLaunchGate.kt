package com.ryaneid.atlascraft.nativev2.ui

/** Serializes renderer launches on the UI thread without holding the Atlas screen open. */
internal class RendererLaunchGate(
    private val nowMs: () -> Long,
    private val after: (Long, () -> Unit) -> Unit,
) {
    private var pending = false
    private var lastLaunchMs: Long? = null

    fun request(
        hostVisible: () -> Boolean,
        rendererAlive: () -> Boolean,
        launch: () -> Unit,
        onTimeout: () -> Unit,
    ) {
        val started = nowMs()
        if (pending || lastLaunchMs?.let { started - it < duplicateWindowMs } == true) return
        pending = true
        fun poll() {
            if (!hostVisible()) {
                pending = false
                return
            }
            val now = nowMs()
            if (!rendererAlive()) {
                pending = false
                lastLaunchMs = now
                launch()
                return
            }
            if (now - started >= teardownLimitMs) {
                pending = false
                onTimeout()
                return
            }
            after(recheckIntervalMs, ::poll)
        }
        poll()
    }

    private companion object {
        const val recheckIntervalMs = 60L
        const val teardownLimitMs = 3_000L
        const val duplicateWindowMs = 400L
    }
}
