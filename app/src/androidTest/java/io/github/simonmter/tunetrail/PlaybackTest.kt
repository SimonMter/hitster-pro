package io.github.simonmter.tunetrail

import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNull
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
                assertNull(main { player.exo.playerError })
                assertTrue("never became ready", System.currentTimeMillis() < deadline)
                Thread.sleep(100)
            }
            Thread.sleep(1000)
            for (speed in listOf(1f, 5f, 10f, 20f, 1f)) {
                main { player.speed = speed }
                Thread.sleep(1500)
                val measured = rate(player, 3000)
                val buffered = main { player.exo.bufferedPosition }
                Log.i("TunetrailTest", "requested=$speed measured=$measured bufferedMs=$buffered durationMs=${main { player.exo.duration }}")
                assertNull(main { player.exo.playerError })
                assertTrue("at $speed x measured $measured", measured > speed * 0.8 && measured < speed * 1.2)
            }
        } finally {
            main { player.exo.release() }
        }
    }

    @Test fun localFileReaches20x() = measure(Uri.fromFile(tone(600)).toString())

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
