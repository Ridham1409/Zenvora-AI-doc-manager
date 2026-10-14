package com.zenvora.app.core.util

import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace

/**
 * Utility helper for managing Firebase Performance Monitoring custom code traces and counters.
 *
 * Example usage:
 * ```kotlin
 * val result = PerformanceTracker.trace("pdf_rendering_time") { trace ->
 *     trace?.putAttribute("file_type", "pdf")
 *     // perform operation
 *     trace?.incrementMetric("pages_rendered", 5)
 *     output
 * }
 * ```
 */
object PerformanceTracker {

    /**
     * Executes the given [block] within a custom Firebase Performance trace.
     * The trace is automatically started and stopped.
     */
    inline fun <T> trace(traceName: String, block: (Trace?) -> T): T {
        val trace: Trace? = try {
            FirebasePerformance.getInstance().newTrace(traceName).apply { start() }
        } catch (_: Exception) {
            null
        }

        return try {
            block(trace)
        } finally {
            try {
                trace?.stop()
            } catch (_: Exception) {}
        }
    }
}
