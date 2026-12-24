package io.github.simonmter.tunetrail

import kotlin.math.abs

const val MAX_SPEED = 20f
private const val FULL_SPEED_TURN = 720f // degrees per second: two turns a second
private const val DEAD_ZONE = 15f

/**
 * Speed for a finger turning the disc at [degreesPerSecond]. Positive (clockwise) fast forwards,
 * negative rewinds, and a resting finger gives 1x. Continuous, and squared so that slow turns
 * allow fine control: a gentle 60 degrees per second is 1.13x.
 */
fun spinSpeed(
    degreesPerSecond: Float,
    maxSpeed: Float = MAX_SPEED,
    fullSpeedTurn: Float = FULL_SPEED_TURN,
    rewind: Boolean = true,
): Float {
    if (degreesPerSecond < 0 && !rewind) return 1f
    if (abs(degreesPerSecond) < DEAD_ZONE) return 1f
    val share = minOf(abs(degreesPerSecond) / fullSpeedTurn, 1f)
    val speed = 1f + (maxSpeed - 1f) * share * share
    return if (degreesPerSecond > 0) speed else -speed
}

/** The shortest way from angle [from] to angle [to], in degrees from -180 to 180. */
fun turn(from: Float, to: Float): Float = ((to - from) % 360f + 540f) % 360f - 180f
