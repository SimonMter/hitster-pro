package io.github.simonmter.tunetrail

import androidx.compose.runtime.*
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class InfoTest {
    @get:Rule val rule = createComposeRule()

    @Test fun cardOpensFromTheButtonAndCloses() {
        rule.setContent {
            var open by remember { mutableStateOf(false) }
            InfoButton({ open = true })
            InfoCard(open, "Title", "The whole story") { open = false }
        }
        rule.onNodeWithText("The whole story").assertDoesNotExist()
        rule.onNodeWithContentDescription("Information").performClick()
        rule.onNodeWithText("The whole story").assertIsDisplayed()
        rule.onNodeWithText("Got it").performClick()
        rule.onNodeWithText("The whole story").assertDoesNotExist()
    }
}
