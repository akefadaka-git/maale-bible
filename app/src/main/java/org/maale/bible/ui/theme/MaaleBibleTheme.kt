package org.maale.bible.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Shared brand tokens used by the Home hero and primary action. */
object MaaleBibleColors {
    val Midnight = Color(0xFF18243D)
    val RoyalGold = Color(0xFFF0C36A)
    val LivingCyan = Color(0xFF76D7D0)
}

@Composable
fun MaaleBibleTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colors, content = content)
}
