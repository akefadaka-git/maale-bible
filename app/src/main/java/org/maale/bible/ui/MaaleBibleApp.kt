package org.maale.bible.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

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
        if (selectedBookId != null) {
            ReaderPlaceholderScreen(
                bookId = selectedBookId.orEmpty(),
                onBack = { selectedBookId = null },
                modifier = contentModifier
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
                AppDestination.SEARCH -> SearchPlaceholderScreen(
                    onSelectBook = { selectedBookId = it },
                    modifier = contentModifier
                )
                AppDestination.BIBLES -> BibleDownloadsScreen(modifier = contentModifier)
            }
        }
    }
}
