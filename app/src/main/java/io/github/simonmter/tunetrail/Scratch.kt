package io.github.simonmter.tunetrail

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

const val SCRATCH_RATE = 44100

/**
 * Synthesises a record scratch: noise through a resonant filter. The harder the disc is turned,
 * the higher and louder it sounds; turning backwards sounds a little lower.
 */
class ScratchVoice {
    /** -1 (fast backwards) to 1 (fast forwards); 0 is silence. */
    @Volatile var motion = 0f
    @Volatile var volume = 1f
    @Volatile var tone = 1f

    private val random = Random(1)
    private var level = 0f
    private var pitch = 0f
    private var low = 0f
    private var band = 0f
    private var phase = 0.0

    val silent get() = motion == 0f && level < 0.001f

    fun fill(out: ShortArray) {
        val m = motion.coerceIn(-1f, 1f)
        val strength = abs(m)
        val targetLevel = if (strength == 0f) 0f else 0.35f + 0.65f * strength
        val targetPitch = (500f + 2500f * strength) * (if (m < 0) 0.7f else 1f) * tone
        for (i in out.indices) {
            level += (targetLevel - level) * 0.003f // a few milliseconds of fade, to avoid clicks
            pitch += (targetPitch - pitch) * 0.002f
            phase = (phase + (7.0 + 9.0 * strength) / SCRATCH_RATE) % 1.0
            // The sweep up and down gives the "wicka" of a hand working the record.
            val sweep = 1f + 0.45f * sin(2 * PI * phase).toFloat()
            val f = 2f * sin(PI * pitch * sweep / SCRATCH_RATE).toFloat()
            low += f * band
            val high = (random.nextFloat() * 2 - 1) - low - 0.18f * band
            band += f * high
            out[i] = (band * level * 0.12f * volume).coerceIn(-1f, 1f).times(Short.MAX_VALUE).toInt().toShort()
        }
    }
}

/** Plays a [ScratchVoice] while the disc is held. All calls come from the main thread. */
class ScratchSound {
    private val voice = ScratchVoice()
    private var thread: Thread? = null
    @Volatile private var held = false

    fun start(volume: Float, tone: Float) {
        stop()
        voice.volume = volume
        voice.tone = tone
        voice.motion = 0f
        held = true
        thread = Thread(::play, "scratch").apply { start() }
    }

    fun move(motion: Float) {
        voice.motion = motion
    }

    /** Fades out and frees the audio output. */
    fun stop() {
        voice.motion = 0f
        held = false
        thread?.join(200)
        thread = null
    }

    private fun play() {
        val format = AudioFormat.Builder()
            .setSampleRate(SCRATCH_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val minimum = AudioTrack.getMinBufferSize(SCRATCH_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(format)
            .setBufferSizeInBytes(minimum)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        try {
            val chunk = ShortArray(512)
            track.play()
            while (held || !voice.silent) {
                voice.fill(chunk)
                track.write(chunk, 0, chunk.size)
            }
        } finally {
            track.release()
        }
    }
}
