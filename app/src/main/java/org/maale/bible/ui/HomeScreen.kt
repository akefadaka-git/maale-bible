package org.maale.bible.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(onOpenBooks: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("ጌኤዦ ማፃኣፖ", style = MaterialTheme.typography.headlineLarge)
        Text("Maale Bible", style = MaterialTheme.typography.titleLarge)
        Text("Read deeply. Learn chapter by chapter. Keep your study private on this device.")
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Genesis · First complete book", style = MaterialTheme.typography.titleLarge)
                Text("50 chapters · Verse-by-verse offline reading · Introduction · Lessons · Quizzes")
                Text("Private notes · Bookmarks · Highlights · Reading progress · Offline search")
                Button(onClick = onOpenBooks) { Text("Open Genesis and browse books") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("One book at a time", style = MaterialTheme.typography.titleMedium)
                Text("Each book is released only after its source content, chapter structure, study material, device tests and APK build are verified.")
            }
        }
        Spacer(Modifier.weight(1f))
        Text("Offline-first · Source-attributed · Maale language edition", style = MaterialTheme.typography.labelSmall)
    }
}
