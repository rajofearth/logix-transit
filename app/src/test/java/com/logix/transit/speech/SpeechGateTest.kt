package com.logix.transit.speech

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechGateTest {
    private fun frame(level: Int) = ShortArray(800) { if (it % 2 == 0) level.toShort() else (-level).toShort() }
    private fun SpeechGate.feed(level: Int, frames: Int) = (1..frames).any { accept(frame(level), 800) }

    @Test
    fun stopsAfterSpeechThenPause() {
        val gate = SpeechGate(50)
        assertFalse(gate.feed(60, 10))
        assertFalse(gate.feed(3000, 20))
        assertFalse("a short breath is not the end", gate.feed(60, 12))
        assertFalse(gate.feed(3000, 10))
        assertTrue(gate.feed(60, 30))
    }

    @Test
    fun speechFromTheFirstFrameIsHeard() {
        val gate = SpeechGate(50)
        gate.feed(3000, 20)
        assertTrue(gate.started)
        assertTrue(gate.feed(400, 40))
    }

    @Test
    fun silenceNeverStarts() {
        val gate = SpeechGate(50)
        assertFalse(gate.feed(60, 120))
        assertFalse(gate.started)
    }
}
