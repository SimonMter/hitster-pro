package io.github.simonmter.tunetrail

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

/**
 * ExoPlayer's audio sink clamps speed to 8x before handing it to its processor chain. This chain
 * ignores the clamped value and applies [speed], so higher factors work.
 */
@OptIn(UnstableApi::class)
@Suppress("DEPRECATION")
private class TurboChain(private val meter: LevelMeter) : DefaultAudioSink.AudioProcessorChain {
    @Volatile var speed = 1f
    private val sonic = SonicAudioProcessor()
    private val tap = TeeAudioProcessor(meter) // copies the audio to the level meter

    override fun getAudioProcessors(): Array<AudioProcessor> = arrayOf(tap, sonic)

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        val s = speed
        meter.speed = s
        sonic.setSpeed(s)
        sonic.setPitch(1f)
        return PlaybackParameters(s)
    }

    override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean) = false

    override fun getMediaDuration(playoutDuration: Long) =
        if (sonic.isActive) sonic.getMediaDuration(playoutDuration) else playoutDuration

    override fun getSkippedOutputFrameCount() = 0L
}

@OptIn(UnstableApi::class)
class TurboPlayer(context: Context) {
    val meter = LevelMeter()
    private val chain = TurboChain(meter)

    val exo: ExoPlayer = ExoPlayer.Builder(
        context,
        object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context).setAudioProcessorChain(chain).build()
        },
    )
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(
                DefaultDataSource.Factory(context) {
                    ChunkedDataSource(DefaultHttpDataSource.Factory().setUserAgent(USER_AGENT).createDataSource())
                },
            ),
        )
        // Fetch the whole song up front: at 20x, the default 50 s of buffer lasts only 2.5 s.
        .setLoadControl(
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(600_000, 600_000, 1_000, 2_000)
                .setTargetBufferBytes(32 * 1024 * 1024)
                // Keep what was played, so that rewinding does not download it again.
                .setBackBuffer(600_000, true)
                .build(),
        )
        .build()
        .apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
        }

    var speed: Float
        get() = chain.speed
        set(value) {
            chain.speed = value
            exo.playbackParameters = PlaybackParameters(value)
        }
}
