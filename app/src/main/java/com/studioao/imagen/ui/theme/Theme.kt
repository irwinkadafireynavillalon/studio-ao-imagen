package com.studioao.imagen.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryDark = Color(0xFF120B20)
val SurfaceDark = Color(0xFF1C142E)
val CardDark = Color(0xFF281C3F)
val AccentGold = Color(0xFFE5C07B)
val AccentGoldBright = Color(0xFFFFD54F)
val AccentPurpleLight = Color(0xFF9C77F5)
val TextPrimary = Color(0xFFF4EFFF)
val TextSecondary = Color(0xFFB9AECF)

private val DarkColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = PrimaryDark,
    secondary = AccentPurpleLight,
    onSecondary = TextPrimary,
    background = PrimaryDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary
)

@Composable
fun StudioAoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
