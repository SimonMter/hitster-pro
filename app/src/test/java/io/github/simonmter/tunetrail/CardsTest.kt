package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardsTest {
    @Test fun parsesCardLinks() {
        assertEquals(Scan.Card("de", 1), Cards.parse("https://www.hitstergame.com/de/00001"))
        assertEquals(Scan.Card("de-aaaa0007", 42), Cards.parse("www.hitstergame.com/de/aaaa0007/00042"))
        assertEquals(Scan.Card("nordics", 7), Cards.parse("https://app.hitsternordics.com/resources/songs/7"))
    }

    @Test fun parsesVideoLinksAndRejectsOthers() {
        assertEquals(Scan.Video("https://youtu.be/abc"), Cards.parse("https://youtu.be/abc"))
        assertNull(Cards.parse("https://example.com/de/1"))
        assertNull(Cards.parse("https://youtube.com.evil.example/x"))
        assertNull(Cards.parse("https://www.hitstergame.com/../secret/1"))
    }

    @Test fun readsQuotedCsv() {
        val csv = "Card#,Artist,Title,URL,Year\r\n3,\"A, B\",\"Say \"\"hi\"\"\",https://youtu.be/x,1999\r\n4,C,D,,2000\r\n"
        assertEquals(listOf(Song(3, "A, B", "Say \"hi\"", "1999", "https://youtu.be/x")), Cards.songs(csv))
    }
}
