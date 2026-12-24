package io.github.simonmter.tunetrail

import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class PlaybackTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    private fun <T> main(block: () -> T): T {
        var result: T? = null
        instrumentation.runOnMainSync { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun tone(seconds: Int): File {
        val rate = 44100
        val data = rate * seconds * 2
        val b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + data).put("WAVEfmt ".toByteArray()).putInt(16)
        b.putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
        b.put("data".toByteArray()).putInt(data)
        repeat(rate * seconds) { b.putShort((8000 * kotlin.math.sin(2 * Math.PI * 440 * it / rate)).toInt().toShort()) }
        return File(context.cacheDir, "tone.wav").apply { writeBytes(b.array()) }
    }

    /** Media seconds played per wall clock second. */
    private fun rate(player: TurboPlayer, millis: Long): Double {
        val p0 = main { player.exo.currentPosition }
        val t0 = System.nanoTime()
        Thread.sleep(millis)
        val p1 = main { player.exo.currentPosition }
        return (p1 - p0) / ((System.nanoTime() - t0) / 1e6)
    }

    private fun measure(uri: String) {
        val player = main { TurboPlayer(context) }
        try {
            main {
                player.exo.setMediaItem(MediaItem.fromUri(uri))
                player.exo.prepare()
                player.exo.play()
            }
            val deadline = System.currentTimeMillis() + 30_000
            while (main { player.exo.playbackState } != Player.STATE_READY) {
                main { player.exo.playerError }?.let { throw AssertionError("playback failed: ${it.cause}", it) }
                assertTrue("never became ready", System.currentTimeMillis() < deadline)
                Thread.sleep(100)
            }
            Thread.sleep(1000)
            for (speed in listOf(1f, 20f)) {
                main { player.speed = speed }
                Thread.sleep(1000)
                val measured = rate(player, 2000)
                val buffered = main { player.exo.bufferedPosition }
                Log.i("TunetrailTest", "requested=$speed measured=$measured bufferedMs=$buffered durationMs=${main { player.exo.duration }}")
                main { player.exo.playerError }?.let { throw AssertionError("playback failed: ${it.cause}", it) }
                assertTrue("at $speed x measured $measured", measured > speed * 0.8 && measured < speed * 1.2)
            }
        } finally {
            main { player.exo.release() }
        }
    }

    @Test fun equaliserHearsTheMusic() {
        val player = main { TurboPlayer(context) }
        try {
            main {
                player.exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(tone(10))))
                player.exo.prepare()
                player.exo.play()
            }
            var peak = 0f
            repeat(40) {
                Thread.sleep(50)
                peak = maxOf(peak, player.meter.now().max())
            }
            assertTrue("peak $peak", peak > 0.5f)
        } finally {
            main { player.exo.release() }
        }
    }

    @Test fun localFileReaches20x() = measure(Uri.fromFile(tone(600)).toString())

    /** Spinning changes speed many times in quick succession; the last value must win. */
    @Test fun survivesRapidSpeedChanges() {
        val player = main { TurboPlayer(context) }
        try {
            main {
                player.exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(tone(600))))
                player.exo.prepare()
                player.exo.play()
            }
            Thread.sleep(2000)
            for (last in listOf(0.5f, 20f, 1f)) {
                for (speed in listOf(2f, 8f, 12f, 20f, 8f, 16f, 8f, last)) {
                    main { player.speed = speed }
                    Thread.sleep(150)
                }
                Thread.sleep(1500) // audio still queued from the earlier speed has to play out
                val measured = rate(player, 2500)
                Log.i("TunetrailTest", "after rapid changes requested=$last measured=$measured")
                assertTrue("at $last x measured $measured", measured > last * 0.85 && measured < last * 1.15) // rough: short window
            }
        } finally {
            main { player.exo.release() }
        }
    }

    @Test fun spinningBackwardsRewinds() {
        val game = main { GameViewModel(context.applicationContext as android.app.Application) }
        val exo = game.player.exo
        try {
            main {
                exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(tone(600))))
                exo.prepare()
                exo.seekTo(300_000)
                game.spinStart()
            }
            Thread.sleep(1000)
            repeat(10) {
                main { game.spin(-10f, 0.1f) }
                Thread.sleep(100)
            }
            val position = main { exo.currentPosition }
            assertTrue("position $position", position in 288_000..293_000)
            main { game.spinEnd() }
            assertTrue("paused before the spin, so paused after it", main { !exo.playWhenReady })
        } finally {
            main { exo.release() }
        }
    }

    @Test fun heldDiscStopsAndSlowSpinPlaysSlowly() {
        val game = main { GameViewModel(context.applicationContext as android.app.Application) }
        val exo = game.player.exo
        try {
            main {
                exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(tone(600))))
                exo.prepare()
                game.spinStart()
            }
            Thread.sleep(1000)
            main { game.spin(0f, 0.1f) }
            Thread.sleep(500)
            assertTrue("moved while held", kotlin.math.abs(rate(game.player, 1000)) < 0.05)
            main { game.spin(0.5f, 0.1f) }
            Thread.sleep(1500)
            val slow = rate(game.player, 2000)
            assertTrue("slow motion measured $slow", slow in 0.4..0.6)
        } finally {
            main { exo.release() }
        }
    }

    @Test fun unlistedCardIsFoundBySearch() {
        val (track, url) = Fallback(context.cacheDir).find(Scan.Card("de-aaaa0075", 1))
        Log.i("TunetrailTest", "guessed $track -> $url")
        assertTrue(track.title.isNotEmpty() && track.artist.isNotEmpty())
        measure(AudioResolver.resolve(url).url)
    }

    @Test fun cardStreamResolvesAndPlays() {
        val lists = SongLists(context.cacheDir)
        val song = lists.songs("hitster-de.csv").first { it.number == 2 }
        val audio = AudioResolver.resolve(song.url)
        measure(audio.url)
    }
}
