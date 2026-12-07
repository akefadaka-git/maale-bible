package org.maale.bible

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class GenesisExperienceInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun genesisReaderIntroductionLessonsQuizNotesAndProgressWorkWithVerifiedBookPackage() {
        composeRule.onNodeWithText("Browse 66 books").performClick()
        composeRule.onNodeWithText("Books of the Maale Bible").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open Genesis").performClick()

        // The Genesis title is rendered by the selected-book route before the
        // offline package is ready, separating navigation from package loading.
        composeRule.onNodeWithText("Genesis").assertIsDisplayed()
        try {
            composeRule.waitUntil(90_000) {
                composeRule.onAllNodesWithText("Chapter 1 of 50").fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithText("Offline book package unavailable")
                        .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            // Preserve the actual Compose tree at the failure point. This distinguishes
            // a still-loading screen from the explicit package-load error state.
            println("GENESIS_LOAD_TIMEOUT_COMPOSE_TREE_BEGIN")
            println(composeRule.onRoot(useUnmergedTree = true).printToString())
            println("GENESIS_LOAD_TIMEOUT_COMPOSE_TREE_END")
            throw failure
        }
        composeRule.onNodeWithText("Genesis").assertIsDisplayed()
        composeRule.onNodeWithText("Verse records:", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Introduction").performClick()
        composeRule.onNodeWithText("About Genesis").assertIsDisplayed()
        composeRule.onNodeWithTag("genesis-introduction-list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Source and licence"))
        composeRule.onNodeWithText("Source and licence").assertIsDisplayed()
        composeRule.onNodeWithText("View CC BY-SA 4.0 licence").assertIsDisplayed()

        composeRule.onNodeWithText("Lesson").performClick()
        composeRule.onNodeWithText("Key lesson").assertIsDisplayed()
        composeRule.onNodeWithText("Reflect and apply").assertIsDisplayed()
        composeRule.onNodeWithTag("genesis-lesson-list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Mark lesson complete"))
        composeRule.onNodeWithText("Mark lesson complete").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("✓ Lesson completed")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("genesis-lesson-list")
            .performScrollToNode(androidx.compose.ui.test.hasText("✓ Lesson completed"))
        composeRule.onNodeWithText("✓ Lesson completed").assertIsDisplayed()

        composeRule.onNodeWithText("Quiz").performClick()
        composeRule.onNodeWithTag("genesis-quiz-list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Chapter knowledge check"))
        composeRule.onNodeWithText("Chapter knowledge check").assertIsDisplayed()
        composeRule.onNodeWithText("Made in God's image").performClick()
        composeRule.onNodeWithTag("genesis-quiz-submit").performScrollTo()
        composeRule.onNodeWithTag("genesis-quiz-submit").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Correct · 1/1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("genesis-quiz-list")
            .performScrollToNode(hasTestTag("genesis-quiz-result"))
        composeRule.onNodeWithText("Correct · 1/1").assertIsDisplayed()

        composeRule.onNodeWithText("Read").performClick()
        composeRule.onAllNodesWithText("☆ Bookmark")[0].performClick()
        composeRule.onNodeWithText("★ Saved").assertIsDisplayed()
        composeRule.onAllNodesWithText("Note")[0].performClick()
        composeRule.onNodeWithText("Private note · 1:1").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("Device test private note")
        composeRule.onNodeWithText("Save note").performClick()

        composeRule.onNodeWithText("My notes").performClick()
        composeRule.onNodeWithText("Device test private note").assertIsDisplayed()

        composeRule.onNodeWithText("Read").performClick()
        composeRule.onNodeWithText("Mark chapter read").performClick()
        composeRule.onNodeWithText("✓ Chapter completed").assertIsDisplayed()
    }
}
