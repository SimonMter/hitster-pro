package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Test

class SpinTest {
    @Test fun speedIsContinuous() {
        assertEquals(1f, spinSpeed(0f))
        assertEquals(1.13f, spinSpeed(60f), 0.005f)
        assertEquals(5.75f, spinSpeed(360f), 0.005f)
        assertEquals(20f, spinSpeed(720f))
        assertEquals(20f, spinSpeed(5000f))
    }

    @Test fun backwardsRewinds() {
        assertEquals(-1.13f, spinSpeed(-60f), 0.005f)
        assertEquals(-20f, spinSpeed(-900f))
    }

    @Test fun turnsTheShortWayAcrossTheSeam() {
        assertEquals(20f, turn(170f, -170f), 0.01f)
        assertEquals(-20f, turn(-170f, 170f), 0.01f)
    }
}
