package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Test

class SpinTest {
    @Test fun turningLikeTheRecordPlaysNormally() {
        assertEquals(1f, spinSpeed(198f))
        assertEquals(1f, spinSpeed(270f, normalTurn = 270f))
    }

    @Test fun slowerIsSlowMotionDownToAStandstill() {
        assertEquals(0f, spinSpeed(0f))
        assertEquals(0.5f, spinSpeed(99f), 0.005f)
        assertEquals(0.1f, spinSpeed(16f))
    }

    @Test fun fasterSkipsAheadContinuously() {
        assertEquals(1.13f, spinSpeed(241f), 0.01f)
        assertEquals(20f, spinSpeed(720f))
        assertEquals(20f, spinSpeed(5000f))
    }

    @Test fun recordSpeedMovesNormalPlayback() = assertEquals(0.5f, spinSpeed(234f, normalTurn = 468f), 0.005f)

    @Test fun backwardsRewinds() {
        assertEquals(-0.5f, spinSpeed(-99f), 0.005f)
        assertEquals(-20f, spinSpeed(-900f))
        assertEquals(1f, spinSpeed(-900f, rewind = false))
    }

    @Test fun turnsTheShortWayAcrossTheSeam() {
        assertEquals(20f, turn(170f, -170f), 0.01f)
        assertEquals(-20f, turn(-170f, 170f), 0.01f)
    }
}
