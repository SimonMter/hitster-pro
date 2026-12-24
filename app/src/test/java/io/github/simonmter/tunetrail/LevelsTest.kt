package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class LevelsTest {
    private fun tone(hz: Int) = FloatArray(1024) { sin(2 * PI * hz * it / 44100).toFloat() }

    private fun loudestBand(hz: Int) = bandStrengths(tone(hz), 44100).let { s -> s.indices.maxBy { s[it] } }

    @Test fun bassAndTrebleLandAtOppositeEnds() {
        assertEquals(0, loudestBand(60))
        assertEquals(BANDS - 1, loudestBand(10000))
        assertTrue(loudestBand(1000) in 4..8)
    }

    @Test fun silenceStaysSilent() = assertEquals(0f, bandStrengths(FloatArray(1024), 44100).max())
}
