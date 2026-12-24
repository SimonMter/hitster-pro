package io.github.simonmter.tunetrail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PlayerButtonsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    // Without this, the permission prompt covers the scanner.
    @Before fun allowCamera() = InstrumentationRegistry.getInstrumentation().run {
        uiAutomation.grantRuntimePermission(targetContext.packageName, android.Manifest.permission.CAMERA)
    }

    private fun game() = ViewModelProvider(rule.activity)[GameViewModel::class.java]

    @Test fun cardModeOffersTheNextScan() {
        rule.runOnUiThread { game().onScanned(Scan.Video("https://youtu.be/uq-gYOrU8bA")) }
        rule.onNodeWithText("Next song").assertDoesNotExist()
        rule.onNodeWithText("Scan next card").assertIsDisplayed().performClick()
        rule.onNodeWithText("Point at the code on the card").assertExists()
    }

    @Test fun randomModeOffersTheNextSong() {
        rule.onNodeWithText("Play a random song").performClick()
        rule.onNodeWithText("Next song").assertIsDisplayed()
        rule.onNodeWithText("Scan next card").assertDoesNotExist()
    }
}
