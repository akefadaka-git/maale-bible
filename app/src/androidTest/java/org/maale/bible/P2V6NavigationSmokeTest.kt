package org.maale.bible

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import android.content.Context
import android.os.Build
import android.util.Log
import android.view.WindowInsets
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

    private fun imeVisible(): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        return composeRule.activity.window.decorView.rootWindowInsets
            ?.isVisible(WindowInsets.Type.ime()) == true
    }

    private fun captureViewportEvidence(label: String, tag: String) {
        val nodes = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        val node = nodes.firstOrNull()
        val decor = composeRule.activity.window.decorView
        val insets = decor.rootWindowInsets
        val imeBottomPx = if (Build.VERSION.SDK_INT >= 30) {
            insets?.getInsets(WindowInsets.Type.ime())?.bottom ?: -1
        } else {
            -1
        }
        val root = composeRule.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        Log.i(
            "P2V6NavigationSmokeTest",
            "VIEWPORT_EVIDENCE label=$label tag=$tag nodes=${nodes.size} " +
                "nodeBoundsInRoot=${node?.boundsInRoot} nodeBoundsInWindow=${node?.boundsInWindow} " +
                "nodeConfig=${node?.config} rootSize=${root.size} decorHeightPx=${decor.height} " +
                "imeVisible=${imeVisible()} imeBottomPx=$imeBottomPx"
        )
        composeRule.onRoot(useUnmergedTree = true).printToLog("P2V6-$label")
    }

    private fun awaitImeHidden() {
        if (Build.VERSION.SDK_INT >= 30) {
            composeRule.waitUntil(5_000L) { !imeVisible() }
        }
    }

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
        mark("genesis-01-filter-catalogue-to-genesis")
        val searchField = composeRule.onNodeWithTag("books_search")
        searchField.performScrollTo()
        searchField.performTextClearance()
        searchField.performTextInput("Genesis")
        captureViewportEvidence("search-after-input-before-ime-dismissal", "books_results_count")
        Espresso.pressBack()
        awaitImeHidden()
        composeRule.waitForIdle()
        captureViewportEvidence("search-after-ime-dismissal", "books_results_count")
        composeRule.onNodeWithTag("books_list")
            .performScrollToNode(hasTestTag("books_results_count"))
        captureViewportEvidence("search-after-count-scroll", "books_results_count")
        awaitText("1 books found")
        composeRule.onNodeWithTag("books_results_count").assertIsDisplayed()

        mark("genesis-02-scroll-single-lazy-list-to-genesis")
        captureViewportEvidence("genesis-before-tag-scroll", "book_card_GEN")
        composeRule.onNodeWithTag("books_list")
            .performScrollToNode(hasTestTag("book_card_GEN"))
        captureViewportEvidence("genesis-after-tag-scroll", "book_card_GEN")
        val genesisCard = composeRule.onNodeWithTag("book_card_GEN")
            .assertIsDisplayed()
            .assertHasClickAction()
        mark("genesis-03-click-genesis")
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
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithTag("reader_canonical_book_identity").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reader_canonical_book_identity").assertIsDisplayed()
        // This navigation smoke test uses no installed scripture package. The reader
        // must reach its explicit unavailable state rather than fabricate chapter text.
        // The navigation contract ends at the reader destination. Scripture availability
        // is edition-dependent and is covered by the dedicated package/reader tests.
        // Do not make a navigation smoke test depend on whether an edition is installed.
        mark("reader-05-reader-back")
        composeRule.onNodeWithText("←").performClick()
        mark("reader-06-learning-back-to-books")
        composeRule.onNodeWithText("‹  All books").performClick()
        awaitText("EXPLORE BY CATEGORY")
        composeRule.onNodeWithText("EXPLORE BY CATEGORY").assertIsDisplayed()
    }

    @Test(timeout = 60_000)
    fun bookCatalogueSearchFiltersGenesisAndKeepsResultReachable() {
        selectEnglish()
        composeRule.onNodeWithText("Explore the Bible").performClick()
        awaitText("EXPLORE BY CATEGORY")
        val searchField = composeRule.onNodeWithTag("books_search")
        searchField.performScrollTo()
        searchField.performTextClearance()
        searchField.performTextInput("Genesis")
        captureViewportEvidence("catalogue-search-after-input-before-ime-dismissal", "books_results_count")
        Espresso.pressBack()
        awaitImeHidden()
        composeRule.waitForIdle()
        captureViewportEvidence("catalogue-search-after-ime-dismissal", "books_results_count")
        composeRule.onNodeWithTag("books_list")
            .performScrollToNode(hasTestTag("books_results_count"))
        captureViewportEvidence("catalogue-search-after-count-scroll", "books_results_count")
        awaitText("1 books found")
        composeRule.onNodeWithTag("books_results_count").assertIsDisplayed()
        captureViewportEvidence("catalogue-genesis-before-tag-scroll", "book_card_GEN")
        composeRule.onNodeWithTag("books_list")
            .performScrollToNode(hasTestTag("book_card_GEN"))
        captureViewportEvidence("catalogue-genesis-after-tag-scroll", "book_card_GEN")
        composeRule.onNodeWithTag("book_card_GEN").assertIsDisplayed()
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
    fun bookLearningCentrePreviewsDraftLearningContentOnlyInDebugBuildAcrossLocales() {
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
        composeRule.onNodeWithText("ዘፍጥረት — መጀመሪያ፣ የሰው ልጅና የእስራኤል ቤተሰብ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ፈተና").performScrollTo()
        composeRule.onNodeWithText("ፈተና").performClick()
        composeRule.onNodeWithText("ጥያቄ 1 ከ 8").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("በዘፍጥረት 1 መሠረት የመጀመሪያው ምዕራፍ እግዚአብሔር ምን እንዳደረገ ያቀርባል?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_option_A").performScrollTo().performClick()
        composeRule.onNodeWithText("መልሱን አረጋግጥ").performScrollTo().performClick()
        composeRule.onNodeWithText("ትክክል").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ቀጣይ ጥያቄ").performScrollTo().performClick()
        composeRule.onNodeWithText("ጥያቄ 2 ከ 8").performScrollTo().assertIsDisplayed()

        mark("draft-05-switch-english")
        composeRule.onNodeWithTag("language_selector").performClick()
        composeRule.onNodeWithTag("language_english").performClick()
        mark("draft-06-assert-english-draft")
        awaitText("Bible book learning centre")
        composeRule.onNodeWithText("Bible book learning centre").performScrollTo()
        composeRule.onNodeWithText("Bible book learning centre").assertIsDisplayed()
        composeRule.onNodeWithText("Introduction").performScrollTo().performClick()
        composeRule.onNodeWithText("Genesis — beginnings, humanity and the family of Israel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Quiz").performScrollTo()
        composeRule.onNodeWithText("Quiz").performClick()
        composeRule.onNodeWithText("According to Genesis 1, what does the opening chapter present God doing?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Check answer").performScrollTo().assertIsDisplayed()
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
