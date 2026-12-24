package io.github.simonmter.tunetrail

import kotlin.math.abs

const val MAX_SPEED = 20f
const val MIN_SPEED = 0.1f // the slowest the audio output can play
const val DEFAULT_RPM = 33
private const val FULL_SPEED_TURN = 720f // degrees per second: two turns a second
private const val DEAD_ZONE = 15f

/**
 * Speed for a finger turning the disc at [degreesPerSecond]; positive is clockwise, negative rewinds.
 * Turning as fast as the record itself ([normalTurn]) gives 1x, slower is slow motion down to a
 * standstill, and faster fast forwards, reaching [maxSpeed] at [fullSpeedTurn]. The fast part is
 * squared, so that there is fine control just above normal speed.
 */
fun spinSpeed(
    degreesPerSecond: Float,
    maxSpeed: Float = MAX_SPEED,
    fullSpeedTurn: Float = FULL_SPEED_TURN,
    rewind: Boolean = true,
    normalTurn: Float = DEFAULT_RPM * 6f,
): Float {
    if (degreesPerSecond < 0 && !rewind) return 1f
    val turn = abs(degreesPerSecond)
    if (turn < DEAD_ZONE) return 0f
    var speed = if (turn <= normalTurn) {
        maxOf(turn / normalTurn, MIN_SPEED)
    } else {
        // A fast record must still leave some room between normal and top speed.
        val full = maxOf(fullSpeedTurn, normalTurn * 1.5f)
        val share = minOf((turn - normalTurn) / (full - normalTurn), 1f)
        1f + (maxSpeed - 1f) * share * share
    }
    if (abs(speed - 1f) < 0.04f) speed = 1f // nobody can hold a finger exactly at normal speed
    return if (degreesPerSecond > 0) speed else -speed
}

/** The shortest way from angle [from] to angle [to], in degrees from -180 to 180. */
fun turn(from: Float, to: Float): Float = ((to - from) % 360f + 540f) % 360f - 180f
