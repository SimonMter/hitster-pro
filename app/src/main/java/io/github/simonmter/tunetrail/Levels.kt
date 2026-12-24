package io.github.simonmter.tunetrail

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

const val BANDS = 12
private const val WINDOW = 1024

/** How strong each of [BANDS] pitches, from bass to treble, is in a block of samples (Goertzel). */
fun bandStrengths(samples: FloatArray, sampleRate: Int): FloatArray = FloatArray(BANDS) { band ->
    val frequency = 60f * (10000f / 60f).pow(band / (BANDS - 1f))
    val k = 2 * cos(2 * PI * frequency / sampleRate).toFloat()
    var s1 = 0f
    var s2 = 0f
    for (x in samples) {
        val s = x + k * s1 - s2
        s2 = s1
        s1 = s
    }
    sqrt(maxOf(0f, s1 * s1 + s2 * s2 - k * s1 * s2)) / samples.size
}

/**
 * Listens in on the decoded audio for the equaliser design. The audio is seen a little before it
 * is heard, so each reading is held back until about when it plays.
 */
@OptIn(UnstableApi::class)
class LevelMeter : TeeAudioProcessor.AudioBufferSink {
    private var rate = 44100
    private var channels = 2
    private val window = FloatArray(WINDOW)
    private var filled = 0
    private var loudest = 0.01f
    private val queue = ArrayDeque<Pair<Long, FloatArray>>() // due time in nanoseconds, levels
    @Volatile var speed = 1f
    private var playAt = 0L

    @Synchronized
    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        rate = sampleRateHz
        channels = channelCount
        filled = 0
        playAt = 0
        queue.clear()
    }

    @Synchronized
    override fun handleBuffer(buffer: ByteBuffer) {
        val pcm = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
        while (pcm.remaining() >= channels) {
            var sum = 0f
            repeat(channels) { sum += pcm.get() / 32768f }
            window[filled++] = sum / channels
            if (filled == WINDOW) {
                filled = 0
                publish(System.nanoTime())
            }
        }
    }

    private fun publish(now: Long) {
        val strengths = bandStrengths(window, rate)
        // Scale to the loudest recent band, so that quiet songs move the bars too.
        loudest = maxOf(loudest * 0.995f, strengths.max(), 0.01f)
        for (i in strengths.indices) strengths[i] = sqrt(strengths[i] / loudest)
        val length = (WINDOW * 1e9 / rate / maxOf(speed, 0.1f)).toLong()
        playAt = maxOf(playAt + length, now + 250_000_000L)
        queue.addLast(playAt to strengths)
        while (queue.size > 200) queue.removeFirst()
    }

    private var current = FloatArray(BANDS)

    /** The levels for what is audible now, falling back to silence when nothing new arrives. */
    @Synchronized
    fun now(time: Long = System.nanoTime()): FloatArray {
        var fresh: FloatArray? = null
        while (queue.isNotEmpty() && queue.first().first <= time) fresh = queue.removeFirst().second
        current = FloatArray(BANDS) { i -> maxOf(fresh?.get(i) ?: 0f, current[i] * 0.82f) }
        return current
    }
}
