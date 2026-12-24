package io.github.simonmter.tunetrail

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar

data class Candidate(val year: Int, val source: String)

data class Verdict(val year: Int, val sources: List<String>)

/**
 * Looks for the year a song first came out, as reissues often carry a much later date.
 * Asks MusicBrainz and the iTunes search. Both can be wrong or unavailable. Blocking.
 */
object Years {
    /** The earliest believable year, or null if nothing speaks against [current]. */
    fun check(artist: String, title: String, current: Int?): Verdict? {
        val name = mainArtist(artist)
        val song = cleanTitle(title)
        val found = listOfNotNull(
            runCatching { iTunes(name, song) }.getOrNull(),
            runCatching { musicBrainz(name, song) }.getOrNull(),
        )
        if (found.isEmpty()) return null
        val floor = runCatching { careerStart(name) }.getOrNull()
        return decide(current, found, floor, Calendar.getInstance().get(Calendar.YEAR))
    }

    /**
     * Reissue dates are late, so the earliest year wins, unless it is before the artist was active.
     * Without knowing when that was, an earlier year needs MusicBrainz or two sources behind it,
     * because a lone shop listing is sometimes decades too early.
     */
    fun decide(current: Int?, found: List<Candidate>, careerStart: Int?, now: Int): Verdict? {
        fun possible(year: Int) = year in 1900..now && (careerStart == null || year >= careerStart)
        val all = found + listOfNotNull(current?.let { Candidate(it, CURRENT) })
        val usable = all.filter { possible(it.year) }.filter { candidate ->
            careerStart != null || current == null || candidate.year >= current ||
                candidate.source == MUSICBRAINZ ||
                found.any { it.source != candidate.source && kotlin.math.abs(it.year - candidate.year) <= 1 }
        }
        val best = usable.minByOrNull { it.year } ?: return null
        // Never move to a later year, unless the current one cannot be right.
        if (current != null && possible(current) && best.year >= current) return null
        return Verdict(best.year, usable.filter { it.year - best.year <= 1 && it.source != CURRENT }.map { it.source }.distinct())
    }

    /** Drops "- 2009 Remaster", "(Radio Edit)", "feat. X" and the like. */
    fun cleanTitle(title: String): String {
        val extra = """(?:remaster|version|edit\b|mix\b|mono|stereo|recording|soundtrack|from |live|feat|ft\.)"""
        return title
            .replace(Regex("""\s+-\s+[^-]*$extra.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[(\[][^)\]]*$extra[^)\]]*[)\]]""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun mainArtist(artist: String): String =
        artist.split(Regex(""",|;|\s+(?:feat\.?|ft\.|featuring)\s+""", RegexOption.IGNORE_CASE)).first().trim()

    private fun plain(text: String) = text.lowercase().filter { it.isLetterOrDigit() }

    private fun sameArtist(a: String, b: String) = plain(a).let { x -> plain(b).let { y -> x.contains(y) || y.contains(x) } }

    private fun iTunes(artist: String, title: String): Candidate? {
        val results = JSONObject(get("https://itunes.apple.com/search?entity=song&limit=100&country=DE&term=${encode("$artist $title")}"))
            .getJSONArray("results")
        return (0 until results.length()).map { results.getJSONObject(it) }
            .filter { plain(cleanTitle(it.optString("trackName"))) == plain(title) && sameArtist(it.optString("artistName"), artist) }
            .mapNotNull { it.optString("releaseDate").take(4).toIntOrNull() }
            .minOrNull()?.let { Candidate(it, "iTunes") }
    }

    private fun musicBrainz(artist: String, title: String): Candidate? {
        val query = "recording:\"${quote(title)}\" AND artist:\"${quote(artist)}\""
        val results = JSONObject(get("https://musicbrainz.org/ws/2/recording?fmt=json&limit=100&query=${encode(query)}"))
            .getJSONArray("recordings")
        return (0 until results.length()).map { results.getJSONObject(it) }
            .filter { it.optInt("score") >= 85 && plain(cleanTitle(it.optString("title"))) == plain(title) }
            .mapNotNull { it.optString("first-release-date").take(4).toIntOrNull() }
            .minOrNull()?.let { Candidate(it, MUSICBRAINZ) }
    }

    /** The year the artist could first have released something. */
    private fun careerStart(artist: String): Int? {
        val query = "artist:\"${quote(artist)}\""
        val first = JSONObject(get("https://musicbrainz.org/ws/2/artist?fmt=json&limit=1&query=${encode(query)}"))
            .getJSONArray("artists").optJSONObject(0) ?: return null
        if (plain(first.optString("name")) != plain(artist)) return null
        val begin = first.optJSONObject("life-span")?.optString("begin")?.take(4)?.toIntOrNull() ?: return null
        // For a person that is the year of birth; hardly anyone releases records before twelve.
        return if (first.optString("type") == "Person") begin + 12 else begin
    }

    private fun quote(text: String) = text.replace("\\", " ").replace("\"", " ")

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")

    /** MusicBrainz often answers "busy", so try a few times with a pause. */
    private fun get(url: String): String {
        repeat(3) { attempt ->
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 10_000
            c.setRequestProperty("User-Agent", "Tunetrail/1.0")
            if (c.responseCode == 200) return c.inputStream.bufferedReader().use { it.readText() }
            if (c.responseCode != 503 && c.responseCode != 429) throw IOException("HTTP ${c.responseCode}")
            Thread.sleep(1200L * (attempt + 1))
        }
        throw IOException("Service is busy")
    }

    private const val CURRENT = "current"
    private const val MUSICBRAINZ = "MusicBrainz"
}
