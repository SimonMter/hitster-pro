package io.github.simonmter.tunetrail

import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val store get() = SettingsStore(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test fun choicesAreSavedAndCanBeReset() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("All songs").performClick()
        rule.onNodeWithText("Start at a random spot").performScrollTo().performClick()
        rule.onNodeWithText("Midnight").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Settings(yearCheck = YearCheck.ALL, randomStart = true, backdrop = Backdrop.MIDNIGHT), store.load())
        rule.onNodeWithText("Reset everything").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Settings(), store.load())
    }

    /** Talks to the real services, so it only reports what they say. */
    @Test fun reportsOnlineYears() {
        for ((artist, title, current) in listOf(
            Triple("Rudi Carrell", "Wann wird's mal wieder richtig Sommer", 2007),
            Triple("Danny & The Juniors", "At The Hop", 1983),
            Triple("Boston", "More Than a Feeling", 1976),
        )) {
            Log.i("TunetrailTest", "year $title current=$current verdict=${Years.check(artist, title, current)}")
        }
    }
}
