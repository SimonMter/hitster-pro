package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YearsTest {
    private fun decide(current: Int?, start: Int?, vararg found: Pair<Int, String>) =
        Years.decide(current, found.map { Candidate(it.first, it.second) }, start, 2026)?.year

    @Test fun replacesAReissueDate() = assertEquals(1975, decide(2007, 1946, 1975 to "MusicBrainz", 2003 to "iTunes"))

    @Test fun rejectsAYearBeforeTheArtistExisted() = assertNull(decide(1976, 1975, 1966 to "iTunes"))

    @Test fun doesNotTrustALoneEarlyShopDate() = assertNull(decide(1983, null, 1957 to "iTunes"))

    @Test fun trustsTwoSourcesThatAgree() = assertEquals(1957, decide(1983, null, 1957 to "iTunes", 1958 to "Other"))

    @Test fun neverMovesAPossibleYearLater() = assertNull(decide(1981, 1962, 1990 to "MusicBrainz"))

    @Test fun cleansTitlesAndArtists() {
        assertEquals("Start Me Up", Years.cleanTitle("Start Me Up - Remastered 2009"))
        assertEquals("Moves Like Jagger", Years.cleanTitle("Moves Like Jagger - Studio Recording From \"The Voice\""))
        assertEquals("Hey", Years.cleanTitle("Hey (feat. Someone) [Radio Edit]"))
        assertEquals("(I Can't Get No) Satisfaction", Years.cleanTitle("(I Can't Get No) Satisfaction - Mono"))
        assertEquals("Mike + The Mechanics", Years.mainArtist("Mike + The Mechanics"))
        assertEquals("Maroon 5", Years.mainArtist("Maroon 5, Christina Aguilera"))
    }
}
