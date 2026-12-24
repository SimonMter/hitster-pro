package io.github.simonmter.tunetrail

import org.json.JSONObject
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Track(val title: String, val artist: String, val year: String, val seconds: Long)

/**
 * For cards the community lists don't cover: the official card database names the Spotify track,
 * Spotify's public embed page names title and artist, and a YouTube search finds audio for them.
 * Nothing is played from Spotify. Blocking.
 */
class Fallback(private val dir: File) {
    fun find(card: Scan.Card): Pair<Track, String> {
        val sku = sku(card.set) ?: throw IOException("This card set is unknown")
        val id = spotifyId(database(), sku, card.number) ?: throw IOException("This card is not in the card database")
        val track = track(get("https://open.spotify.com/embed/track/$id"))
        return track to search(track)
    }

    private fun database(): String {
        val cache = File(dir, "gameset_database.json")
        if (cache.exists() && System.currentTimeMillis() - cache.lastModified() < 24 * 60 * 60 * 1000) return cache.readText()
        return try {
            get("https://hitster.jumboplay.com/hitster-assets/gameset_database.json").also { cache.writeText(it) }
        } catch (e: IOException) {
            if (cache.exists()) cache.readText() else throw e
        }
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", USER_AGENT)
        if (c.responseCode != 200) throw IOException("Lookup failed (${c.responseCode} from ${c.url.host})")
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    private fun search(track: Track): String {
        AudioResolver.init
        val query = "${track.artist} ${track.title}"
        for (filter in listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS, YoutubeSearchQueryHandlerFactory.VIDEOS)) {
            val extractor = ServiceList.YouTube.getSearchExtractor(query, listOf(filter), "")
            extractor.fetchPage()
            val hits = extractor.initialPage.items.filterIsInstance<StreamInfoItem>().take(5)
            // A result about as long as the Spotify track is most likely the same recording.
            val best = hits.firstOrNull { kotlin.math.abs(it.duration - track.seconds) <= 10 } ?: hits.firstOrNull()
            if (best != null) return best.url
        }
        throw IOException("YouTube has no result for this card")
    }

    companion object {
        /** The plain German link (no set code) belongs to the first German edition. */
        fun sku(set: String): String? =
            if (set == "de") "aaaa0002" else Regex("""aaa[a-z]\d{4}""").find(set)?.value

        fun spotifyId(database: String, sku: String, number: Int): String? {
            val sets = JSONObject(database).getJSONArray("gamesets")
            for (i in 0 until sets.length()) {
                val set = sets.getJSONObject(i)
                if (set.getString("sku") != sku) continue
                val cards = set.getJSONObject("gameset_data").getJSONArray("cards")
                for (j in 0 until cards.length()) {
                    val card = cards.getJSONObject(j)
                    if (card.getString("CardNumber").toIntOrNull() == number) {
                        return card.getString("Spotify").takeIf { it.matches(Regex("[A-Za-z0-9]{22}")) }
                    }
                }
            }
            return null
        }

        fun track(page: String): Track {
            val json = Regex("""<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
                .find(page)?.groupValues?.get(1) ?: throw IOException("Spotify's page has changed; cannot read the title")
            val entity = JSONObject(json).getJSONObject("props").getJSONObject("pageProps")
                .getJSONObject("state").getJSONObject("data").getJSONObject("entity")
            val artists = entity.getJSONArray("artists")
            return Track(
                title = entity.getString("name"),
                artist = (0 until artists.length()).joinToString(", ") { artists.getJSONObject(it).getString("name") },
                year = entity.optJSONObject("releaseDate")?.optString("isoString")?.take(4).orEmpty(),
                seconds = entity.optLong("duration") / 1000,
            )
        }
    }
}
