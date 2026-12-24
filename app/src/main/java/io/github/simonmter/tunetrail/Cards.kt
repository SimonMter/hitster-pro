package io.github.simonmter.tunetrail

/** What a scanned QR code points at. */
sealed interface Scan {
    /** A printed game card: [set] names the song list, [number] the card in it. */
    data class Card(val set: String, val number: Int) : Scan

    /** A QR code that links straight to a video, e.g. one you printed yourself. */
    data class Video(val url: String) : Scan
}

data class Song(val number: Int, val artist: String, val title: String, val year: String, val url: String)

object Cards {
    private val card = Regex("""^(?:https?://)?(?:www\.)?hitstergame\.com/([a-z0-9/-]+?)/(\d+)/?$""", RegexOption.IGNORE_CASE)
    private val nordic = Regex("""^(?:https?://)?app\.hitsternordics\.com/resources/songs/(\d+)/?$""", RegexOption.IGNORE_CASE)
    private val video = Regex("""^https?://(?:(?:www\.|m\.|music\.)?youtube\.com/|youtu\.be/)\S+$""", RegexOption.IGNORE_CASE)

    fun parse(text: String): Scan? {
        val t = text.trim()
        card.matchEntire(t)?.let { m ->
            val number = m.groupValues[2].toIntOrNull() ?: return null
            return Scan.Card(m.groupValues[1].lowercase().replace('/', '-'), number)
        }
        nordic.matchEntire(t)?.let { m ->
            return Scan.Card("nordics", m.groupValues[1].toIntOrNull() ?: return null)
        }
        return if (video.matches(t)) Scan.Video(t) else null
    }

    /** Minimal RFC 4180 reader: quoted fields may contain commas, quotes and newlines. */
    fun csvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        fun endField() { row.add(field.toString()); field.clear() }
        fun endRow() { endField(); if (row.any { it.isNotEmpty() }) rows.add(row); row = mutableListOf() }
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                if (c != '"') field.append(c)
                else if (text.getOrNull(i + 1) == '"') { field.append('"'); i++ }
                else quoted = false
            } else when (c) {
                '"' -> quoted = true
                ',' -> endField()
                '\n' -> endRow()
                '\r' -> Unit
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }

    fun songs(csv: String): List<Song> {
        val rows = csvRows(csv.removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptyList()
        fun column(name: String) = header.indexOf(name)
        val number = column("Card#"); val url = column("URL")
        if (number < 0 || url < 0) return emptyList()
        val artist = column("Artist"); val title = column("Title"); val year = column("Year")
        return rows.drop(1).mapNotNull { r ->
            val n = r.getOrNull(number)?.trim()?.toIntOrNull() ?: return@mapNotNull null
            val link = r.getOrNull(url)?.trim().orEmpty()
            if (link.isEmpty()) return@mapNotNull null
            Song(n, r.getOrElse(artist) { "" }, r.getOrElse(title) { "" }, r.getOrElse(year) { "" }, link)
        }
    }
}
