package com.logix.transit.speech

import kotlin.math.sqrt

/** Decides from loudness when someone starts and stops talking. Feed it fixed-length frames. */
class SpeechGate(private val frameMs: Int) {
    private var floor = Double.MAX_VALUE
    private var peak = 0.0
    private var loudFrames = 0
    private var quietMs = 0
    var started = false
        private set

    /** Returns true once speech has started and then stopped. */
    fun accept(samples: ShortArray, count: Int): Boolean {
        val level = rms(samples, count)
        floor = minOf(floor * 1.01, level.coerceAtLeast(1.0))
        peak = maxOf(peak, level)
        // The share of the peak keeps steady street noise from counting as speech.
        val threshold = maxOf(floor * 2.5, peak * 0.22, MIN_LEVEL).coerceAtMost(MAX_LEVEL)
        if (level > threshold) {
            loudFrames++
            quietMs = 0
            if (loudFrames * frameMs >= START_MS) started = true
        } else {
            quietMs += frameMs
            if (!started) loudFrames = 0
        }
        return started && quietMs >= END_MS
    }

    private fun rms(samples: ShortArray, count: Int): Double {
        if (count <= 0) return 0.0
        var sum = 0.0
        for (i in 0 until count) sum += samples[i].toDouble() * samples[i]
        return sqrt(sum / count)
    }

    private companion object {
        const val MIN_LEVEL = 220.0
        const val MAX_LEVEL = 2500.0
        const val START_MS = 150
        const val END_MS = 1000
    }
}
