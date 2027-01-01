package com.maxrave.simpmusic.ui.screen.player.content.nuit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NuitWaveformTest {
    @Test
    fun anUnmeasuredSongIsAnEvenLine() {
        val levels = nuitWaveform(null, expected = 250)
        assertEquals(NUIT_WAVEFORM_BARS, levels.size)
        assertTrue(levels.all { it == NUIT_WAITING_LEVEL })
        assertTrue(nuitWaveform(floatArrayOf(), expected = 0).all { it == NUIT_WAITING_LEVEL })
    }

    @Test
    fun theLoudestPartFillsTheHeight() {
        val levels = nuitWaveform(FloatArray(200) { if (it >= 100) 0.8f else 0.4f }, expected = 200, count = 10)
        assertEquals(1f, levels.last(), 0.001f)
        assertTrue(levels.first() < levels.last() && levels.first() > NUIT_WAITING_LEVEL)
    }

    @Test
    fun theStartOfASongStaysAtItsStart() {
        // A quarter of the outline is known: three bars out of ten, the last one only in part.
        val levels = nuitWaveform(FloatArray(50) { 1f }, expected = 200, count = 10)
        assertEquals(3, levels.count { it > NUIT_WAITING_LEVEL })
        assertTrue(levels.take(3).all { it > NUIT_WAITING_LEVEL })
    }

    @Test
    fun aVeryShortSongStillDrawsEveryBar() {
        assertEquals(48, nuitWaveform(floatArrayOf(0.5f, 1f), expected = 2).count { it in 0f..1f })
    }
}
