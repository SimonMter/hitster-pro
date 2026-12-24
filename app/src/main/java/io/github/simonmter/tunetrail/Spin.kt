package io.github.simonmter.tunetrail

private val STEPS = listOf(1f, 2f, 3f, 5f, 8f, 12f, 16f, 20f)

/**
 * Playback speed for a finger turning the disc at [degreesPerSecond] (clockwise is positive).
 * Two turns a second give 20x. Coarse steps avoid reconfiguring the audio output all the time.
 */
fun spinSpeed(degreesPerSecond: Float): Float = STEPS.lastOrNull { it <= degreesPerSecond / 36f } ?: 1f

/** The shortest way from angle [from] to angle [to], in degrees from -180 to 180. */
fun turn(from: Float, to: Float): Float = ((to - from) % 360f + 540f) % 360f - 180f
