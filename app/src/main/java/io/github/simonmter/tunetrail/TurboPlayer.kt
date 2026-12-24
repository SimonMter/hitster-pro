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
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

val SPEEDS = listOf(1f, 2f, 5f, 10f, 20f)

/**
 * ExoPlayer's audio sink clamps speed to 8x before handing it to its processor chain. This chain
 * ignores the clamped value and applies [speed], so higher factors work.
 */
@OptIn(UnstableApi::class)
@Suppress("DEPRECATION")
private class TurboChain : DefaultAudioSink.AudioProcessorChain {
    @Volatile var speed = 1f
    private val sonic = SonicAudioProcessor()

    override fun getAudioProcessors(): Array<AudioProcessor> = arrayOf(sonic)

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        val s = speed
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
    private val chain = TurboChain()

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
                DefaultDataSource.Factory(context, DefaultHttpDataSource.Factory().setUserAgent(USER_AGENT)),
            ),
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
