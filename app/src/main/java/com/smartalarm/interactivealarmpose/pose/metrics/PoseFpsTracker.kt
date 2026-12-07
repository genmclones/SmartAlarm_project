package com.smartalarm.interactivealarmpose.pose.metrics

class PoseFpsTracker {
    private var windowStart = 0L
    private var frames = 0
    fun record(timestampMs: Long): Float {
        if (windowStart == 0L) windowStart = timestampMs
        frames++
        val elapsed = (timestampMs - windowStart).coerceAtLeast(1)
        return frames * 1000f / elapsed
    }
}
