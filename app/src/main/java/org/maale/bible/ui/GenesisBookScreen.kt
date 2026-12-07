package org.maale.bible.ui

import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maale.bible.data.content.OfflineScriptureStore
import org.maale.bible.data.content.ScriptureSearchResult
import org.maale.bible.study.GenesisChapterStudy
import org.maale.bible.study.GenesisLearningStore
import org.maale.bible.study.GenesisStudyGuide

private const val GENESIS_CONTENT_LOAD_TAG = "GenesisContentLoad"

private enum class GenesisTab(val label: String) {
    READ("Read"), INTRO("Introduction"), LESSON("Lesson"), QUIZ("Quiz"), NOTES("My notes")
}

@Composable
fun GenesisBookScreen(
    onBack: () -> Unit,
    initialChapter: Int = 1,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val learning = remember(context) { GenesisLearningStore(context) }
    var store by remember { mutableStateOf<OfflineScriptureStore?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableIntStateOf(initialChapter.coerceIn(1, 50)) }
    var selectedTab by remember { mutableStateOf(GenesisTab.READ) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(context) {
        val loadStartedAt = SystemClock.elapsedRealtime()
        Log.i(GENESIS_CONTENT_LOAD_TAG, "Genesis screen entered; starting bundled package install/open")
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val installStartedAt = SystemClock.elapsedRealtime()
                val descriptor = OfflineScriptureStore.installBundledGenesis(context)
                Log.i(
                    GENESIS_CONTENT_LOAD_TAG,
                    "Bundled package install/verification completed in " +
                        (SystemClock.elapsedRealtime() - installStartedAt) +
                        "ms; edition=${descriptor.editionId}; bytes=${descriptor.databaseBytes}; " +
                        "chapters=${descriptor.chapterCount}; verses=${descriptor.verseCount}",
                )
                val openStartedAt = SystemClock.elapsedRealtime()
                val opened = OfflineScriptureStore.openInstalled(context, "MDYTWF / mdyeth")
                    ?: error("Genesis offline content was not installed")
                Log.i(
                    GENESIS_CONTENT_LOAD_TAG,
                    "Installed package open/database validation completed in " +
                        (SystemClock.elapsedRealtime() - openStartedAt) + "ms",
                )
                opened
            }.onFailure { failure ->
                Log.e(
                    GENESIS_CONTENT_LOAD_TAG,
                    "Genesis package install/open failed after " +
                        (SystemClock.elapsedRealtime() - loadStartedAt) + "ms",
                    failure,
                )
            }
        }
        // Compose state must only be published from Android's main dispatcher.
        // Keep this explicit even though LaunchedEffect normally resumes on its
        // composition context: instrumented test dispatchers can resume continuations
        // on a worker thread after the IO-bound package verification completes.
        withContext(Dispatchers.Main.immediate) {
            result.onSuccess {
                Log.i(
                    GENESIS_CONTENT_LOAD_TAG,
                    "Genesis store published to UI after " +
                        (SystemClock.elapsedRealtime() - loadStartedAt) + "ms",
                )
                store = it
            }.onFailure {
                loadError = "Genesis content could not be loaded. The test build must contain the verified Genesis package."
            }
        }
    }
    DisposableEffect(store) {
        onDispose { store?.close() }
    }
    val study = GenesisStudyGuide.chapters.getOrNull(selectedChapter - 1)
    val verses = remember(store, selectedChapter) {
        store?.chapter("GEN", selectedChapter).orEmpty()
    }
    refresh

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBack) { Text("‹ Books") }
            Text("GENESIS  ·  1 OF 66", style = MaterialTheme.typography.labelMedium)
        }
        Text("Genesis", style = MaterialTheme.typography.headlineMedium)
        Text("50 chapters · Maale 2008 · Offline study", style = MaterialTheme.typography.bodySmall)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    "Read " + learning.completedChapterCount() + " / 50 chapters",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(
                    learning.completedLessonCount().toString() + " / 50 lessons",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        TabRow(selectedTabIndex = selectedTab.ordinal) {
            GenesisTab.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = { Text(tab.label, maxLines = 1) },
                )
            }
        }
        if (loadError != null) {
            Card(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Offline book package unavailable", style = MaterialTheme.typography.titleMedium)
                    Text(loadError.orEmpty(), modifier = Modifier.padding(top = 8.dp))
                }
            }
        } else if (store == null) {
            Text("Verifying Genesis source and preparing offline reading…", modifier = Modifier.padding(20.dp))
        } else {
            when (selectedTab) {
                GenesisTab.READ -> GenesisReaderTab(
                    chapter = selectedChapter,
                    verses = verses,
                    learning = learning,
                    onChapterChange = { selectedChapter = it },
                    onRefresh = { refresh++ },
                )
                GenesisTab.INTRO -> GenesisIntroductionTab()
                GenesisTab.LESSON -> GenesisLessonTab(
                    study = study,
                    chapter = selectedChapter,
                    learning = learning,
                    onChapterChange = { selectedChapter = it },
                    onRefresh = { refresh++ },
                )
                GenesisTab.QUIZ -> GenesisQuizTab(
                    study = study,
                    chapter = selectedChapter,
                    learning = learning,
                    onRefresh = { refresh++ },
                )
                GenesisTab.NOTES -> GenesisNotesTab(learning.notes())
            }
        }
    }
}

@Composable
private fun GenesisReaderTab(
    chapter: Int,
    verses: List<ScriptureSearchResult>,
    learning: GenesisLearningStore,
    onChapterChange: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    var noteTarget by remember { mutableStateOf<String?>(null) }
    var noteText by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OutlinedButton(onClick = { if (chapter > 1) onChapterChange(chapter - 1) }, enabled = chapter > 1) {
                Text("Previous")
            }
            Text("Chapter " + chapter + " of 50", modifier = Modifier.padding(top = 14.dp))
            OutlinedButton(onClick = { if (chapter < 50) onChapterChange(chapter + 1) }, enabled = chapter < 50) {
                Text("Next")
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            (1..50).forEach { number ->
                TextButton(onClick = { onChapterChange(number) }) {
                    Text(number.toString(), color = if (number == chapter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (verses.isEmpty()) {
            Text("No source verses are available for this chapter.", modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(verses, key = { it.verseRef }) { verse ->
                    val bookmarked = learning.isBookmarked(chapter, verse.verseRef)
                    val highlighted = learning.isHighlighted(chapter, verse.verseRef)
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(
                                chapter.toString() + ":" + verse.verseRef,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(verse.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 5.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { learning.toggleBookmark(chapter, verse.verseRef); onRefresh() }) {
                                    Text(if (bookmarked) "★ Saved" else "☆ Bookmark")
                                }
                                TextButton(onClick = { learning.toggleHighlight(chapter, verse.verseRef); onRefresh() }) {
                                    Text(if (highlighted) "Highlighted" else "Highlight")
                                }
                                TextButton(onClick = {
                                    noteTarget = verse.verseRef
                                    noteText = learning.note(chapter, verse.verseRef)
                                }) { Text("Note") }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { learning.markChapterRead(chapter); onRefresh() }) {
                Text(if (learning.isChapterRead(chapter)) "✓ Chapter completed" else "Mark chapter read")
            }
            Text("Verse records: " + verses.size, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
        }
    }
    if (noteTarget != null) {
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text("Private note · " + chapter + ":" + noteTarget) },
            text = {
                TextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    placeholder = { Text("Write a note stored only on this device") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    learning.saveNote(chapter, noteTarget.orEmpty(), noteText)
                    noteTarget = null
                    onRefresh()
                }) { Text("Save note") }
            },
            dismissButton = { TextButton(onClick = { noteTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun GenesisIntroductionTab() {
    val uriHandler = LocalUriHandler.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize().padding(top = 12.dp).testTag("genesis-introduction-list")) {
        item {
            Text(
                "Editorial study guide · Separate from the Maale scripture translation · Specialist review pending",
                style = MaterialTheme.typography.labelSmall,
            )
        }
        item { StudyCard("About Genesis", GenesisStudyGuide.bookIntroduction) }
        item { StudyCard("Historical context", GenesisStudyGuide.historicalContext) }
        item { StudyCard("Purpose", GenesisStudyGuide.purpose) }
        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("Major themes", style = MaterialTheme.typography.titleMedium)
                    GenesisStudyGuide.themes.forEach { Text("• " + it, modifier = Modifier.padding(top = 5.dp)) }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("Book outline", style = MaterialTheme.typography.titleMedium)
                    GenesisStudyGuide.outline.forEach { Text(it, modifier = Modifier.padding(top = 6.dp)) }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text("Source and licence", style = MaterialTheme.typography.titleMedium)
                    Text("Maale Bible (ጌኤዦ ማፃኣፖ) © 2008 The Word for the World International and the Bible Society of Ethiopia.")
                    Text("Licensed under Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0).")
                    Text("Modification notice: USFM source text is parsed and formatted for offline reading. Scripture wording is not intentionally corrected, paraphrased or translated by this application.")
                    TextButton(onClick = { uriHandler.openUri("https://creativecommons.org/licenses/by-sa/4.0/") }) {
                        Text("View CC BY-SA 4.0 licence")
                    }
                }
            }
        }
    }
}

@Composable
private fun GenesisLessonTab(
    study: GenesisChapterStudy?,
    chapter: Int,
    learning: GenesisLearningStore,
    onChapterChange: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    if (study == null) return
    var isCompleted by remember(chapter, learning) {
        mutableStateOf(learning.isLessonComplete(chapter))
    }
    LazyColumn(Modifier.fillMaxSize().padding(top = 12.dp).testTag("genesis-lesson-list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { StudyCard("Chapter " + chapter + " · " + study.title, study.summary) }
        item { StudyCard("Key lesson", study.lesson) }
        item { StudyCard("Reflect and apply", study.reflection) }
        item {
            Button(
                onClick = {
                    learning.markLessonComplete(chapter)
                    isCompleted = learning.isLessonComplete(chapter)
                    onRefresh()
                },
                enabled = !isCompleted,
            ) {
                Text(if (isCompleted) "✓ Lesson completed" else "Mark lesson complete")
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = { if (chapter > 1) onChapterChange(chapter - 1) }, enabled = chapter > 1) { Text("Previous chapter") }
                Button(onClick = { if (chapter < 50) onChapterChange(chapter + 1) }, enabled = chapter < 50) { Text("Next chapter") }
            }
        }
        item { Text("Study notes are editorial learning material, separate from the licensed Maale scripture text.", style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
private fun GenesisQuizTab(
    study: GenesisChapterStudy?,
    chapter: Int,
    learning: GenesisLearningStore,
    onRefresh: () -> Unit,
) {
    if (study == null) return
    var selected by remember(chapter) { mutableIntStateOf(-1) }
    var submitted by remember(chapter) { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(top = 14.dp).testTag("genesis-quiz-list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Chapter knowledge check", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Text("Question 1 of 1 · Previous score: " + (learning.quizScore(chapter) ?: "Not attempted"))
        }
        item {
            Card {
                Column(Modifier.padding(16.dp)) {
                    Text(study.question, style = MaterialTheme.typography.titleMedium)
                    study.options.forEachIndexed { index, option ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = index; submitted = false },
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            RadioButton(selected = selected == index, onClick = { selected = index; submitted = false })
                            Text(option, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    if (selected >= 0) {
                        submitted = true
                        learning.saveQuizScore(chapter, if (selected == study.correctIndex) 1 else 0, 1)
                        onRefresh()
                    }
                },
                enabled = selected >= 0,
                modifier = Modifier.testTag("genesis-quiz-submit"),
            ) { Text("Check answer") }
        }
        if (submitted) {
            item {
                val correct = selected == study.correctIndex
                Column(Modifier.testTag("genesis-quiz-result")) {
                    StudyCard(if (correct) "Correct · 1/1" else "Not quite · 0/1", study.explanation)
                }
            }
        }
    }
}

@Composable
private fun GenesisNotesTab(notes: List<org.maale.bible.study.SavedGenesisNote>) {
    if (notes.isEmpty()) {
        Text("Your private Genesis notes will appear here. Add a note from any verse in the Read tab.", modifier = Modifier.padding(18.dp))
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(notes, key = { it.chapter.toString() + ":" + it.verseRef }) { note ->
                StudyCard("Genesis " + note.chapter + ":" + note.verseRef, note.text)
            }
        }
    }
}

@Composable
private fun StudyCard(title: String, body: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun GenesisSearchScreen(
    onOpenGenesis: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ScriptureSearchResult>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize().padding(18.dp)) {
        Text("Search Maale Scripture", style = MaterialTheme.typography.headlineSmall)
        Text("Search the installed Genesis text offline.", style = MaterialTheme.typography.bodySmall)
        Text(
            "The current FTS5 tokenizer is an engineering baseline and has not yet been linguistically qualified for Maale.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextField(
            value = query,
            onValueChange = { query = it.take(256) },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            placeholder = { Text("Enter a word or phrase") },
            singleLine = true,
        )
        Button(
            onClick = {
                runCatching {
                    OfflineScriptureStore.installBundledGenesis(context)
                    OfflineScriptureStore.openInstalled(context, "MDYTWF / mdyeth")?.use {
                        it.search(query, 50)
                    }.orEmpty()
                }.onSuccess { results = it; error = null }
                    .onFailure { error = "Search package is not available in this build." }
            },
            enabled = query.isNotBlank(),
            modifier = Modifier.padding(top = 8.dp),
        ) { Text("Search offline") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(Modifier.weight(1f).padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results, key = { it.chapter.toString() + ":" + it.verseRef }) { result ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Text("Genesis " + result.chapter + ":" + result.verseRef, style = MaterialTheme.typography.labelMedium)
                        Text(result.text, modifier = Modifier.padding(vertical = 5.dp))
                        TextButton(onClick = { onOpenGenesis(result.chapter) }) { Text("Open chapter") }
                    }
                }
            }
        }
    }
}
