package io.github.simonmter.tunetrail

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class DiscTest {
    @get:Rule val rule = createComposeRule()

    private val speeds = mutableListOf<Float>()
    private var taps = 0
    private var ends = 0

    private fun show() = rule.setContent {
        Disc(
            playing = false, speed = 1f, onTap = { taps++ }, onSpinStart = {}, onSpin = { speed, _ -> speeds += speed },
            onSpinEnd = { ends++ }, accent = Color.Yellow, ink = Color.Black, modifier = Modifier.size(300.dp),
        )
    }

    private fun TouchInjectionScope.at(degrees: Double) = Offset(
        centerX + width * 0.35f * cos(Math.toRadians(degrees)).toFloat(),
        centerY + width * 0.35f * sin(Math.toRadians(degrees)).toFloat(),
    )

    /** One second of circling; then returns the speeds reported, without the first, partial sample. */
    private fun spin(degreesPerSecond: Double): List<Float> {
        show()
        val disc = rule.onNodeWithContentDescription("Play")
        rule.mainClock.autoAdvance = false
        disc.performTouchInput { down(at(0.0)) }
        // One frame per move, so that the disc's timer runs in between, as it does under a real finger.
        for (i in 1..60) {
            disc.performTouchInput { moveTo(at(degreesPerSecond * i * 0.016), delayMillis = 0) }
            rule.mainClock.advanceTimeBy(16)
        }
        return speeds.drop(1)
    }

    private fun release() {
        rule.onNodeWithContentDescription("Play").performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun fastTurnsGiveTopSpeed() {
        val seen = spin(900.0)
        assertEquals("$seen", 20f, seen.max())
        release()
        assertEquals(1, ends)
        assertEquals(0, taps)
    }

    @Test fun slowerTurnGivesAnInBetweenSpeed() {
        val last = spin(240.0).last()
        assertEquals(spinSpeed(240f), last, 0.5f)
    }

    @Test fun turningSlowerThanTheRecordIsSlowMotion() {
        val last = spin(99.0).last()
        assertEquals(0.5f, last, 0.1f)
    }

    @Test fun turningBackwardsRewinds() {
        val seen = spin(-900.0)
        assertEquals("$seen", -20f, seen.min())
    }

    @Test fun restingFingerStopsTheRecord() {
        spin(800.0)
        rule.onNodeWithContentDescription("Play").performTouchInput { advanceEventTime(600) }
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        assertEquals("$speeds", 0f, speeds.last())
    }

    @Test fun tapIsNotASpin() {
        show()
        rule.onNodeWithContentDescription("Play").performTouchInput { down(center); up() }
        rule.waitForIdle()
        assertEquals(1, taps)
        assertEquals(0, ends)
    }
}
