package org.maale.bible.study

import android.content.Context
import android.content.SharedPreferences

data class SavedGenesisNote(
    val chapter: Int,
    val verseRef: String,
    val text: String,
)

class GenesisLearningStore(context: Context) {
    private val preferences: SharedPreferences =
        context.getSharedPreferences("genesis-learning-private-v1", Context.MODE_PRIVATE)

    private fun referenceKey(chapter: Int, verseRef: String) =
        "$chapter:$verseRef"

    fun isBookmarked(chapter: Int, verseRef: String): Boolean =
        preferences.getStringSet("bookmarks", emptySet()).orEmpty()
            .contains(referenceKey(chapter, verseRef))

    fun toggleBookmark(chapter: Int, verseRef: String): Boolean {
        val values = preferences.getStringSet("bookmarks", emptySet()).orEmpty().toMutableSet()
        val key = referenceKey(chapter, verseRef)
        val added = if (values.contains(key)) {
            values.remove(key)
            false
        } else {
            values.add(key)
            true
        }
        preferences.edit().putStringSet("bookmarks", values).apply()
        return added
    }

    fun isHighlighted(chapter: Int, verseRef: String): Boolean =
        preferences.getStringSet("highlights", emptySet()).orEmpty()
            .contains(referenceKey(chapter, verseRef))

    fun toggleHighlight(chapter: Int, verseRef: String): Boolean {
        val values = preferences.getStringSet("highlights", emptySet()).orEmpty().toMutableSet()
        val key = referenceKey(chapter, verseRef)
        val added = if (values.contains(key)) {
            values.remove(key)
            false
        } else {
            values.add(key)
            true
        }
        preferences.edit().putStringSet("highlights", values).apply()
        return added
    }

    fun note(chapter: Int, verseRef: String): String =
        preferences.getString("note:${referenceKey(chapter, verseRef)}", "").orEmpty()

    fun saveNote(chapter: Int, verseRef: String, text: String) {
        val key = "note:${referenceKey(chapter, verseRef)}"
        preferences.edit().apply {
            if (text.isBlank()) remove(key) else putString(key, text.trim())
        }.apply()
    }

    fun notes(): List<SavedGenesisNote> = preferences.all.entries.mapNotNull { entry ->
        if (!entry.key.startsWith("note:")) return@mapNotNull null
        val match = Regex("note:(\\d+):(.+)").matchEntire(entry.key) ?: return@mapNotNull null
        val text = entry.value as? String ?: return@mapNotNull null
        if (text.isBlank()) return@mapNotNull null
        SavedGenesisNote(match.groupValues[1].toInt(), match.groupValues[2], text)
    }.sortedWith(compareBy<SavedGenesisNote> { it.chapter }.thenBy { it.verseRef })

    fun markChapterRead(chapter: Int) {
        val values = preferences.getStringSet("read-chapters", emptySet()).orEmpty().toMutableSet()
        values.add(chapter.toString())
        preferences.edit().putStringSet("read-chapters", values).apply()
    }

    fun isChapterRead(chapter: Int): Boolean =
        preferences.getStringSet("read-chapters", emptySet()).orEmpty().contains(chapter.toString())

    fun completedChapterCount(): Int =
        preferences.getStringSet("read-chapters", emptySet()).orEmpty().size

    fun markLessonComplete(chapter: Int) {
        val values = preferences.getStringSet("completed-lessons", emptySet()).orEmpty().toMutableSet()
        values.add(chapter.toString())
        preferences.edit().putStringSet("completed-lessons", values).apply()
    }

    fun isLessonComplete(chapter: Int): Boolean =
        preferences.getStringSet("completed-lessons", emptySet()).orEmpty().contains(chapter.toString())

    fun completedLessonCount(): Int =
        preferences.getStringSet("completed-lessons", emptySet()).orEmpty().size

    fun saveQuizScore(chapter: Int, score: Int, total: Int) {
        require(score in 0..total && total > 0)
        preferences.edit().putString("quiz:$chapter", "$score/$total").apply()
    }

    fun quizScore(chapter: Int): String? =
        preferences.getString("quiz:$chapter", null)

    fun savedNoteCount(): Int = notes().size
    fun bookmarkCount(): Int =
        preferences.getStringSet("bookmarks", emptySet()).orEmpty().size
}
