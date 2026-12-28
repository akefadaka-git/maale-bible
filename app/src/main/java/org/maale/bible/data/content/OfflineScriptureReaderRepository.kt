package org.maale.bible.data.content

/**
 * Reader-facing projection of the canonical offline content store.
 *
 * The repository deliberately exposes only chapter navigation and verse text.
 * It does not install content, infer publication eligibility, or bypass the
 * store's integrity and trust validation.
 */
data class ScriptureChapter(
    val bookId: String,
    val number: Int,
    val verses: List<ScriptureVerse>,
)

data class ScriptureVerse(
    val reference: String,
    val text: String,
)

class OfflineScriptureReaderRepository(
    private val store: OfflineScriptureStore,
) : AutoCloseable {
    fun availableChapters(bookId: String): List<Int> = store.chapters(bookId)

    /**
     * Returns null when the selected book/chapter has no verses in this
     * installed edition. Invalid book IDs and chapter numbers remain rejected
     * by the underlying store contract.
     */
    fun loadChapter(bookId: String, chapterNumber: Int): ScriptureChapter? {
        val rows = store.chapter(bookId, chapterNumber)
        if (rows.isEmpty()) return null
        return ScriptureChapter(
            bookId = bookId,
            number = chapterNumber,
            verses = rows.map { row ->
                ScriptureVerse(reference = row.verseRef, text = row.text)
            },
        )
    }

    override fun close() = store.close()
}
