package org.maale.bible.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private enum class AppDestination(val label: String) {
    HOME("Home"),
    BOOKS("Books"),
    SEARCH("Search"),
    BIBLES("Bibles")
}

@Composable
fun MaaleBibleApp() {
    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var selectedBookId by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableIntStateOf(1) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item && selectedBookId == null,
                        onClick = {
                            selectedBookId = null
                            destination = item
                        },
                        icon = {},
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        if (selectedBookId == "GEN") {
            GenesisBookScreen(
                onBack = { selectedBookId = null },
                initialChapter = selectedChapter,
                modifier = contentModifier,
            )
        } else if (selectedBookId != null) {
            BookReleaseScreen(
                bookId = selectedBookId.orEmpty(),
                onBack = { selectedBookId = null },
                modifier = contentModifier,
            )
        } else {
            when (destination) {
                AppDestination.HOME -> HomeScreen(
                    onOpenBooks = { destination = AppDestination.BOOKS },
                    modifier = contentModifier
                )
                AppDestination.BOOKS -> BooksScreen(
                    onSelectBook = { selectedBookId = it },
                    modifier = contentModifier
                )
                AppDestination.SEARCH -> GenesisSearchScreen(
                    onOpenGenesis = {
                        selectedChapter = it
                        selectedBookId = "GEN"
                    },
                    modifier = contentModifier,
                )
                AppDestination.BIBLES -> BibleDownloadsScreen(modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun BookReleaseScreen(
    bookId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val book = org.maale.bible.data.catalog.CanonicalBookCatalog.find(bookId)
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(book?.englishName ?: bookId, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Text("This book will be integrated after the Genesis release gate passes.")
        androidx.compose.material3.Button(onClick = onBack) { Text("Back to books") }
    }
}
