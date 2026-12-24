package io.github.simonmter.tunetrail

import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

private object HttpDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val c = URL(request.url()).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 20_000
        c.requestMethod = request.httpMethod()
        c.setRequestProperty("User-Agent", USER_AGENT)
        request.headers().forEach { (name, values) ->
            c.setRequestProperty(name, null)
            values.forEach { c.addRequestProperty(name, it) }
        }
        request.dataToSend()?.let { body ->
            c.doOutput = true
            c.outputStream.use { it.write(body) }
        }
        val code = c.responseCode
        if (code == 429) throw ReCaptchaException("YouTube is rate limiting this connection", request.url())
        val body = (if (code >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() }
        return Response(code, c.responseMessage, c.headerFields.filterKeys { it != null }, body, c.url.toString())
    }
}

/** An audio stream ready to be handed to the player. */
data class Audio(val url: String, val videoTitle: String)

/** Resolves a video link to a direct audio stream (no ads are part of it). Blocking. */
object AudioResolver {
    val init by lazy { NewPipe.init(HttpDownloader) }

    fun resolve(videoUrl: String): Audio {
        init
        repeat(5) {
            val audio = extract(videoUrl)
            if (servesWholeFile(audio.url)) return audio
        }
        throw IOException("YouTube refused the audio stream. Please try again.")
    }

    /**
     * YouTube sometimes hands out an address that serves the first megabyte and then answers 403.
     * Asking for one byte past that point tells such an address apart before playback starts.
     */
    private fun servesWholeFile(url: String): Boolean {
        val size = Regex("""[?&]clen=(\d+)""").find(url)?.groupValues?.get(1)?.toLong()
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 20_000
        c.setRequestProperty("User-Agent", USER_AGENT)
        val byte = if (size != null) size - 1 else 1_500_000
        c.setRequestProperty("Range", "bytes=$byte-$byte")
        return c.responseCode != 403
    }

    private fun extract(videoUrl: String): Audio {
        val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
        fun Stream.direct() = isUrl && deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
        // Prefer a plain audio stream of about 128 kbit/s; fall back to audio+video.
        val url = info.audioStreams.filter { it.direct() }
            .minByOrNull { kotlin.math.abs(it.averageBitrate - 128) }?.content
            ?: info.videoStreams.firstOrNull { it.direct() }?.content
            ?: throw IOException("No playable audio for this video")
        return Audio(url, info.name)
    }
}

data class SongSet(val file: String, val name: String)

/** Downloads the community card lists and keeps a copy for offline lookups. Blocking. */
class SongLists(private val dir: File) {
    private val base = "https://raw.githubusercontent.com/andygruber/songseeker-hitster-playlists/main/"

    private fun text(file: String): String {
        val cache = File(dir, file)
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < 24 * 60 * 60 * 1000
        if (fresh) return cache.readText()
        return try {
            val c = URL(base + file).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            if (c.responseCode == 404) throw IOException("There is no song list for this card set yet")
            if (c.responseCode != 200) throw IOException("Song list download failed (${c.responseCode})")
            c.inputStream.bufferedReader().use { it.readText() }.also { cache.writeText(it) }
        } catch (e: IOException) {
            if (cache.exists()) cache.readText() else throw e
        }
    }

    fun sets(): List<SongSet> = Cards.csvRows(text("playlists.csv")).drop(1)
        .filter { it.size >= 2 }
        .map { SongSet(it[0], it[1].trim()) }

    fun songs(file: String): List<Song> = Cards.songs(text(file))
}
