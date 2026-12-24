package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FallbackTest {
    @Test fun findsSetCode() {
        assertEquals("aaaa0075", Fallback.sku("de-aaaa0075"))
        assertEquals("aaaa0002", Fallback.sku("de"))
        assertNull(Fallback.sku("nordics"))
    }

    @Test fun findsCardInDatabase() {
        val db = """{"gamesets":[{"sku":"aaaa0075","gameset_data":{"cards":[
            {"CardNumber":"00007","Spotify":"0123456789abcdefghijkl"}]}}]}"""
        assertEquals("0123456789abcdefghijkl", Fallback.spotifyId(db, "aaaa0075", 7))
        assertNull(Fallback.spotifyId(db, "aaaa0075", 8))
        assertNull(Fallback.spotifyId(db, "aaaa0001", 7))
    }

    @Test fun readsTrackFromEmbedPage() {
        val page = """<script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{"state":{"data":
            {"entity":{"name":"Song","artists":[{"name":"A"},{"name":"B"}],"duration":181000,
            "releaseDate":{"isoString":"1999-01-02T00:00:00Z"}}}}}}}}</script>"""
        assertEquals(Track("Song", "A, B", "1999", 181), Fallback.track(page))
    }
}
