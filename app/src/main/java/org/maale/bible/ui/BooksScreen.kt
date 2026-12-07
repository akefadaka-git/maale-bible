package org.maale.bible.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.maale.bible.data.catalog.CanonicalBookCatalog

@Composable
fun BooksScreen(onSelectBook: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Books of the Maale Bible", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Genesis is the first complete book release. The remaining books will be integrated one at a time.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(CanonicalBookCatalog.books, key = { it.usfmId }) { book ->
                val available = book.usfmId == "GEN"
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onSelectBook(book.usfmId) }
                        .semantics { contentDescription = "Open " + book.englishName }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(book.order.toString() + ". " + book.englishName, style = MaterialTheme.typography.titleMedium)
                        Text(book.usfmId + if (available) " · 50 chapters" else "", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        if (available) "Available" else "In sequence",
                        color = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                HorizontalDivider()
            }
        }
    }
}
