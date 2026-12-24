package io.github.simonmter.tunetrail

import org.junit.Assert.assertEquals
import org.junit.Test

class IconChoiceTest {
    @Test fun eachThemeGetsItsOwnIcon() =
        assertEquals(
            listOf("tunetrail", "neon", "sunset", "sea", "forest", "candy", "paper", "gold"),
            Look.THEMES.map { AppIcon.nearest(it.second).key },
        )
}
