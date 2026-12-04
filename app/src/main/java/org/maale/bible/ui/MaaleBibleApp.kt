package org.maale.bible.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalContext
import android.util.Log
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import org.maale.bible.R

private enum class AppDestination(val label: Int) {
    HOME(R.string.nav_home),
    BOOKS(R.string.nav_books),
    SEARCH(R.string.nav_search),
    BIBLES(R.string.nav_bibles),
    ATLAS(R.string.nav_atlas),
    LISTEN(R.string.nav_listen),
    STUDY(R.string.nav_study)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaaleBibleApp() {
    val context = LocalContext.current
    var language by remember { mutableStateOf(AppLanguage.load(context)) }
    val baseConfiguration = LocalConfiguration.current
    val localizedConfiguration = remember(baseConfiguration, language) {
        Configuration(baseConfiguration).apply {
            setLocales(LocaleList.forLanguageTags(language.tag))
        }
    }
    val localizedContext = remember(context, localizedConfiguration) {
        context.createConfigurationContext(localizedConfiguration)
    }

    // Compose stringResource reads LocalResources, not only LocalConfiguration.
    // Provide both so changing the in-app language updates every resource-backed label immediately.
    CompositionLocalProvider(
        LocalConfiguration provides localizedConfiguration,
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources
    ) {
        var destination by remember { mutableStateOf(AppDestination.HOME) }
        var selectedBookId by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(selectedBookId) { Log.i("MaaleBibleNavigation", "selectedBookId=$selectedBookId") }
        var readingBookId by remember { mutableStateOf<String?>(null) }
        var readingChapter by remember { mutableIntStateOf(1) }
        var readingVerseRef by remember { mutableStateOf<String?>(null) }
        var languageMenuExpanded by remember { mutableStateOf(false) }
        var accountOpen by remember { mutableStateOf(false) }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    actions = {
                        TextButton(onClick = { accountOpen = !accountOpen }) {
                            Text(stringResource(R.string.account_open))
                        }
                        TextButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.testTag("language_selector")) {
                            Text(stringResource(R.string.language_label))
                        }
                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            if (language == AppLanguage.MAALE) {
                                Text(
                                    stringResource(R.string.language_fallback_notice),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.language_maale)) },
                                modifier = Modifier.testTag("language_maale"),
                                onClick = {
                                    language = AppLanguage.MAALE
                                    AppLanguage.save(context, language)
                                    languageMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.language_amharic)) },
                                modifier = Modifier.testTag("language_amharic"),
                                onClick = {
                                    language = AppLanguage.AMHARIC
                                    AppLanguage.save(context, language)
                                    languageMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.language_english)) },
                                modifier = Modifier.testTag("language_english"),
                                onClick = {
                                    language = AppLanguage.ENGLISH
                                    AppLanguage.save(context, language)
                                    languageMenuExpanded = false
                                }
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    AppDestination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = destination == item && selectedBookId == null,
                            onClick = { selectedBookId = null; readingBookId = null; readingChapter = 1; readingVerseRef = null; destination = item },
                            icon = {},
                            label = { Text(stringResource(item.label)) }
                        )
                    }
                }
            }
        ) { padding ->
            if (accountOpen) {
                AccountScreen(onContinueAsGuest = { accountOpen = false }, onAuthenticated = { accountOpen = false }, modifier = Modifier.padding(padding))
            } else if (readingBookId != null) {
                ReaderPlaceholderScreen(
                    readingBookId!!,
                    onBack = { readingBookId = null; readingVerseRef = null },
                    modifier = Modifier.padding(padding),
                    initialChapter = readingChapter,
                    initialVerseRef = readingVerseRef
                )
            } else if (selectedBookId != null) {
                BookLearningScreen(
                    bookId = selectedBookId!!,
                    onBack = { selectedBookId = null },
                    onOpenReader = { readingChapter = 1; readingVerseRef = null; readingBookId = it },
                    modifier = Modifier.padding(padding)
                )
            } else when (destination) {
                AppDestination.HOME -> HomeScreen(
                    { destination = AppDestination.BOOKS },
                    Modifier.padding(padding)
                )
                AppDestination.BOOKS -> BooksScreen(
                    onSelectBook = { bookId ->
                        Log.i("MaaleBibleNavigation", "onSelectBook invoked: $bookId")
                        selectedBookId = bookId
                    },
                    onOpenAtlas = { destination = AppDestination.ATLAS },
                    modifier = Modifier.padding(padding)
                )
                AppDestination.SEARCH -> SearchPlaceholderScreen(
                    onSelectBook = { selectedBookId = it },
                    onSelectPassage = { bookId, chapter, verseRef ->
                        selectedBookId = null
                        readingBookId = bookId
                        readingChapter = chapter
                        readingVerseRef = verseRef
                    },
                    modifier = Modifier.padding(padding)
                )
                AppDestination.BIBLES -> BibleDownloadsScreen(Modifier.padding(padding))
                AppDestination.ATLAS -> BibleAtlasScreen(Modifier.padding(padding))
                AppDestination.LISTEN -> AudioPlaceholderScreen(Modifier.padding(padding))
                AppDestination.STUDY -> SmartStudyWorkspaceScreen(Modifier.padding(padding))
            }
        }
    }
}
