package io.github.simonmter.tunetrail

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class InfoTest {
    @get:Rule val rule = createComposeRule()

    @Test fun messageShowsOnlyAfterTapping() {
        rule.setContent { InfoButton("The whole story", Color.Red) }
        rule.onNodeWithText("The whole story").assertDoesNotExist()
        rule.onNodeWithContentDescription("Information").performClick()
        rule.onNodeWithText("The whole story").assertIsDisplayed()
        rule.onNodeWithText("OK").performClick()
        rule.onNodeWithText("The whole story").assertDoesNotExist()
    }
}
