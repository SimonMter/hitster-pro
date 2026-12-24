package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Test

class SpinTest {
    @Test fun fasterTurnsMeanHigherSpeed() {
        assertEquals(1f, spinSpeed(-900f))
        assertEquals(1f, spinSpeed(0f))
        assertEquals(5f, spinSpeed(200f))
        assertEquals(20f, spinSpeed(720f))
        assertEquals(20f, spinSpeed(5000f))
    }

    @Test fun turnsTheShortWayAcrossTheSeam() {
        assertEquals(20f, turn(170f, -170f), 0.01f)
        assertEquals(-20f, turn(-170f, 170f), 0.01f)
    }
}
