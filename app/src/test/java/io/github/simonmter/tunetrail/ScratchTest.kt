package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class ScratchTest {
    private val voice = ScratchVoice()
    private val out = ShortArray(SCRATCH_RATE / 2)

    private fun loudness(motion: Float): Double {
        voice.motion = motion
        voice.fill(out)
        return sqrt(out.sumOf { it.toDouble() * it } / out.size)
    }

    @Test fun silentUntilMoved() = assertEquals(0.0, loudness(0f), 0.0)

    @Test fun louderWhenTurnedHarderAndNeverClips() {
        val slow = loudness(0.05f)
        val fast = loudness(1f)
        assertTrue("$slow $fast", slow > 300 && fast > slow)
        assertTrue(out.count { abs(it.toInt()) >= 32767 } < out.size / 100)
        assertTrue(loudness(-1f) > 300)
    }

    @Test fun fadesOutWhenTheFingerStops() {
        loudness(1f)
        loudness(0f)
        assertTrue(voice.silent)
    }
}
