package org.maale.bible

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.maale.bible.data.auth.AuthApiClient

class P2V6NavigationSmokeTest {
    private fun mark(step: String) = Log.i("P2V6NavigationSmokeTest", step)

    private fun awaitText(text: String, timeoutMillis: Long = 10_000L) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun selectEnglish() {
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
    }

    private fun revealGenesisCard() {
        // The Old Testament list is deterministic: item 0 is the Law heading
        // and item 1 is Genesis. Scroll by index first, then wait for the lazy
        // item to enter the semantics tree before resolving its click action.
        mark("genesis-01-select-old-testament")
        composeRule.onNodeWithTag("testament_old").performClick()
        composeRule.onNodeWithTag("books_category_all").performClick()
        composeRule.waitForIdle()

        mark("genesis-02-scroll-to-genesis-card-by-semantics")
        // Resolve and reveal the tagged lazy item through the list's own
        // scroll semantics. A numeric index is brittle when grouped headings
        // or additional lazy items are inserted before the book cards.
        composeRule.onNodeWithTag("books_list")
            .performScrollToNode(hasTestTag("book_card_GEN"))
        composeRule.waitForIdle()
        mark("genesis-03-await-visible-genesis-card")
        composeRule.waitUntil(10_000L) {
            runCatching {
                composeRule.onNodeWithTag("book_card_GEN").assertIsDisplayed()
            }.isSuccess
        }
        mark("genesis-04-reveal-genesis-card")
        val genesisCard = composeRule.onNodeWithTag("book_card_GEN")
            .assertIsDisplayed()
            .assertHasClickAction()
        mark("genesis-05-click-genesis")
        genesisCard.performClick()
    }

    private fun openGenesisLearningCentre() {
        awaitText("Explore the Bible")
        composeRule.onNodeWithText("Explore the Bible").performClick()
        awaitText("EXPLORE BY CATEGORY")
        revealGenesisCard()
        awaitText("Genesis")
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithTag("book_learning_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithTag("learning_centre_title").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("learning_centre_title").performScrollTo().assertIsDisplayed()
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetLanguagePreference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("maale_bible_preferences", Context.MODE_PRIVATE)
            .edit().clear().commit()
        // Each test must start from a newly composed first-launch state. Clearing
        // SharedPreferences alone does not reset the already-running Compose state.
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
    }

    @Test
    fun languageSelectionAppliesAmharicAndEnglishInterfaceResources() {
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_maale").performClick()
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_amharic").performClick()
        composeRule.onNodeWithText("የማሌ መጽሐፍ ቅዱስ").assertIsDisplayed()
        composeRule.onNodeWithText("መነሻ").assertIsDisplayed()

        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
        composeRule.onNodeWithText("Maale Bible").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
    }

    @Test
    fun accountEntryDoesNotBlockGuestReadingOrClaimAuthentication() {
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
        composeRule.onNodeWithText("Account").performClick()
        composeRule.onNodeWithText("Your account").assertIsDisplayed()
        composeRule.onNodeWithText("Account service not connected").assertIsDisplayed()
        assertFalse(AuthApiClient.isConfigured)
        composeRule.onNodeWithTag("account_login_submit").assertIsNotEnabled()
        composeRule.onNodeWithText("Register").performClick()
        composeRule.onNodeWithTag("account_register_request_otp").assertIsNotEnabled()
        composeRule.onNodeWithText("Continue reading as guest").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Explore the Bible").performScrollTo().assertIsDisplayed()
    }

    @Test(timeout = 60_000)
    fun homeBooksAndGenesisLearningCentreAreReachable() {
        mark("nav-01-select-english")
        selectEnglish()
        mark("nav-02-assert-home")
        awaitText("ጌኤዦ ማፃኣፖ")
        composeRule.onNodeWithText("ጌኤዦ ማፃኣፖ").assertIsDisplayed()
        mark("nav-03-open-books")
        openGenesisLearningCentre()
        mark("nav-04-assert-learning-centre-tabs")
        awaitText("Introduction")
        composeRule.onNodeWithText("Introduction").performScrollTo()
        composeRule.onNodeWithText("Introduction").assertIsDisplayed()
        composeRule.onNodeWithText("Inductive study").performScrollTo()
        composeRule.onNodeWithText("Inductive study").assertIsDisplayed()
        composeRule.onNodeWithText("Quiz").performScrollTo()
        composeRule.onNodeWithText("Quiz").assertIsDisplayed()
    }

    @Test(timeout = 60_000)
    fun genesisLearningCentreReaderAndBackNavigationAreReachable() {
        mark("reader-01-select-english")
        selectEnglish()
        mark("reader-02-open-learning-centre")
        openGenesisLearningCentre()
        mark("reader-03-open-reader")
        composeRule.onNodeWithText("Open this book in the Bible reader").performScrollTo().performClick()
        mark("reader-04-await-canonical-reader")
        awaitText("Canonical book ID • GEN")
        composeRule.onNodeWithText("Canonical book ID • GEN").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Verified Maale scripture text is not available in this build yet."
        ).performScrollTo().assertIsDisplayed()
        mark("reader-05-reader-back")
        composeRule.onNodeWithText("←").performClick()
        mark("reader-06-learning-back-to-books")
        composeRule.onNodeWithText("‹  All books").performClick()
        awaitText("EXPLORE BY CATEGORY")
        composeRule.onNodeWithText("EXPLORE BY CATEGORY").assertIsDisplayed()
    }

    @Test(timeout = 60_000)
    fun searchDestinationRemainsReachableAfterBooksNavigation() {
        mark("search-01-select-english")
        selectEnglish()
        mark("search-02-open-books")
        composeRule.onNodeWithText("Explore the Bible").performClick()
        awaitText("EXPLORE BY CATEGORY")
        mark("search-03-open-search")
        composeRule.onNodeWithText("Search").performClick()
        mark("search-04-await-search-screen")
        awaitText("Search with purpose.")
        composeRule.onNodeWithText("Search with purpose.").assertIsDisplayed()
    }

    @Test(timeout = 60_000)
    fun bookLearningCentreKeepsDraftLearningContentUnavailableInBothLocales() {
        mark("draft-01-select-amharic")
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_amharic").performClick()
        // Use the primary Home action instead of relying on a narrow
        // seven-item bottom-navigation target.
        mark("draft-02-open-books")
        composeRule.onNodeWithText("መጽሐፍ ቅዱሱን ያስሱ").performClick()
        awaitText("EXPLORE BY CATEGORY")
        mark("draft-03-reveal-genesis")
        revealGenesisCard()
        awaitText("Genesis")
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithTag("book_learning_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithTag("learning_centre_title").fetchSemanticsNodes().isNotEmpty()
        }
        mark("draft-04-scroll-to-amharic-learning-centre")
        composeRule.onNodeWithTag("learning_centre_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("የመጽሐፉ መግቢያ · እንግሊዝኛና አማርኛ").performScrollTo()
        composeRule.onNodeWithText("የመጽሐፉ መግቢያ · እንግሊዝኛና አማርኛ").assertIsDisplayed()
        composeRule.onNodeWithText("ፈተና").performScrollTo()
        composeRule.onNodeWithText("ፈተና").performClick()
        composeRule.onNodeWithText("ፈተናው ገና አልተዘጋጀም").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("በዘፍጥረት 1 መሠረት የመጀመሪያው ምዕራፍ እግዚአብሔር ምን እንዳደረገ ያቀርባል?").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("መልሱን አረጋግጥ").fetchSemanticsNodes().isEmpty())

        mark("draft-05-switch-english")
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
        mark("draft-06-assert-english-draft")
        awaitText("Bible book learning centre")
        composeRule.onNodeWithText("Bible book learning centre").performScrollTo()
        composeRule.onNodeWithText("Bible book learning centre").assertIsDisplayed()
        composeRule.onNodeWithText("Quiz").performScrollTo()
        composeRule.onNodeWithText("Quiz").performClick()
        composeRule.onNodeWithText("Quiz not yet available").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("According to Genesis 1, what does the opening chapter present God doing?").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Check answer").fetchSemanticsNodes().isEmpty())
    }


    @Test(timeout = 60_000)
    fun maaleIsFirstLaunchDefaultAndLocaleChoicePersistsAcrossActivityRecreation() {
        // @Before clears the stored choice and recreates the activity, so this
        // assertion verifies the actual first-launch default rather than enum order.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("maale_bible_preferences", Context.MODE_PRIVATE)
        assertEquals(null, preferences.getString("ui_language", null))
        composeRule.onNodeWithText("ጌዔዦ ማፃኣፖ ቡሊ ዛጌ", substring = false).assertIsDisplayed()

        composeRule.onNodeWithTag("language_selector")
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithTag("language_maale")
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithTag("language_amharic")
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithTag("language_english")
            .assertIsDisplayed()
            .assertHasClickAction()
        composeRule.onNodeWithText(
            "ማኣሎ ሙኡጫ ጊኢጊንቲ ሃሣ ዛጊንቲባኣሢ ፖራንጄሦና ዻዊንታኔ።",
            substring = false
        ).assertIsDisplayed()

        // Amharic: immediate rendering and persistence after Activity recreation.
        composeRule.onNodeWithTag("language_amharic").performClick()
        assertEquals("am", preferences.getString("ui_language", null))
        composeRule.onNodeWithText("መጽሐፍ ቅዱሱን ያስሱ", substring = false).assertIsDisplayed()
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("መጽሐፍ ቅዱሱን ያስሱ", substring = false).assertIsDisplayed()

        // English: immediate rendering and persistence after Activity recreation.
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
        assertEquals("en", preferences.getString("ui_language", null))
        composeRule.onNodeWithText("Explore the Bible", substring = false).assertIsDisplayed()
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Explore the Bible", substring = false).assertIsDisplayed()

        // Maale remains selectable after other locales and persists across Activity recreation.
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_maale").performClick()
        assertEquals("mdy", preferences.getString("ui_language", null))
        composeRule.onNodeWithText("ጌዔዦ ማፃኣፖ ቡሊ ዛጌ", substring = false).assertIsDisplayed()
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ጌዔዦ ማፃኣፖ ቡሊ ዛጌ", substring = false).assertIsDisplayed()
    }

}
