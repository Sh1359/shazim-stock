package com.shazim.stockmanagement.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OffWhiteBg = Color(0xFFFAF8F5)
val OffWhiteSurface = Color(0xFFFFFDF9)
val LightOrange = Color(0xFFFF8C42)
val DarkOrange = Color(0xFFEA580C)
val SoftOrangeTint = Color(0xFFFFF2E6)
val CharcoalText = Color(0xFF1E293B)
val MutedText = Color(0xFF64748B)

private val ShazimColorScheme = lightColorScheme(
    primary = LightOrange,
    onPrimary = Color.White,
    primaryContainer = SoftOrangeTint,
    onPrimaryContainer = DarkOrange,
    background = OffWhiteBg,
    onBackground = CharcoalText,
    surface = OffWhiteSurface,
    onSurface = CharcoalText,
    surfaceVariant = Color(0xFFF4EFE8),
    onSurfaceVariant = MutedText
)

@Composable
fun ShazimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShazimColorScheme,
        content = content
    )
}
