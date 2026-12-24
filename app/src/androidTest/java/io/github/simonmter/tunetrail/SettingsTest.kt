package io.github.simonmter.tunetrail

import android.util.Log
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
        rule.waitForIdle()
        assertEquals(Settings(yearCheck = YearCheck.ALL, randomStart = true), store.load().copy(look = Look())) // the look has its own test
        rule.onNodeWithText("Reset everything").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Settings(), store.load().copy(look = Look()))
    }

    /**
     * The preview disc never stops turning, so this test moves the clock itself, and clicks
     * without scrolling, which would wait for the screen to come to rest.
     */
    private fun tap(node: SemanticsNodeInteraction) {
        node.performSemanticsAction(SemanticsActions.OnClick)
        rule.mainClock.advanceTimeBy(600)
    }

    @Test fun looksCanBeChosenSavedAndRestored() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tap(rule.onNodeWithText("Customize"))
        tap(rule.onNodeWithText("Candy"))
        val candy = Look.THEMES.first { it.first == "Candy" }.second
        assertEquals(candy, store.load().look)
        tap(rule.onAllNodesWithText("Save")[0])
        tap(rule.onNodeWithText("Back to the original look"))
        assertEquals(Look(), store.load().look)
        assertEquals(candy, store.savedLook(1))
        tap(rule.onAllNodesWithText("Use")[0])
        assertEquals(candy, store.load().look)
        tap(rule.onNodeWithText("Back to the original look"))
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
