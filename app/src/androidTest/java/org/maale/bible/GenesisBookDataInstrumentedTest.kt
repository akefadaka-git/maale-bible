package org.maale.bible

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maale.bible.data.content.OfflineScriptureStore
import org.maale.bible.study.GenesisStudyGuide
import org.maale.bible.study.GenesisLearningStore

class GenesisBookDataInstrumentedTest {
    @Test
    fun privateNotesBookmarksHighlightsAndProgressPersistLocally() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val preferences = context.getSharedPreferences("genesis-learning-private-v1", android.content.Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        val first = GenesisLearningStore(context)
        first.saveNote(1, "1", "Private device-only note")
        first.toggleBookmark(1, "1")
        first.toggleHighlight(1, "1")
        first.markChapterRead(1)
        first.markLessonComplete(1)
        first.saveQuizScore(1, 1, 1)

        val reopened = GenesisLearningStore(context)
        assertEquals("Private device-only note", reopened.note(1, "1"))
        assertTrue(reopened.isBookmarked(1, "1"))
        assertTrue(reopened.isHighlighted(1, "1"))
        assertTrue(reopened.isChapterRead(1))
        assertTrue(reopened.isLessonComplete(1))
        assertEquals("1/1", reopened.quizScore(1))
        preferences.edit().clear().commit()
    }

    @Test
    fun verifiedMaaleGenesisPackageContainsAllFiftyChaptersAndStudyMaterial() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        OfflineScriptureStore.installBundledGenesis(context)
        OfflineScriptureStore.openInstalled(context, "MDYTWF / mdyeth")!!.use { store ->
            val chapters = store.chapters("GEN")
            assertEquals((1..50).toList(), chapters)
            for (chapter in chapters) {
                val verses = store.chapter("GEN", chapter)
                assertTrue("Genesis chapter " + chapter + " must contain verse records", verses.isNotEmpty())
                assertEquals(verses.size, verses.map { it.verseRef }.distinct().size)
                assertNotNull(store.passage("GEN", chapter, verses.first().verseRef))
            }
        }
        assertEquals((1..50).toList(), GenesisStudyGuide.chapters.map { it.chapter })
        GenesisStudyGuide.chapters.forEach { study ->
            assertTrue(study.summary.isNotBlank())
            assertTrue(study.lesson.isNotBlank())
            assertTrue(study.question.isNotBlank())
            assertEquals(4, study.options.size)
            assertTrue(study.correctIndex in study.options.indices)
            assertTrue(study.explanation.isNotBlank())
            assertTrue(study.reflection.isNotBlank())
        }
    }
}
