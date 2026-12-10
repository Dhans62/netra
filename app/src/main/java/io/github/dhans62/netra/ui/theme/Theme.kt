package io.github.dhans62.netra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class Palette(
    val bg: Color,
    val surface: Color,
    val highlight: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val tag: Color,
    val tagInk: Color,
    val ok: Color,
    val onInk: Color,
)

val LightPalette = Palette(
    bg = Color(0xFFE6EBEF), surface = Color(0xFFF6F8FA), highlight = Color(0xFFDAE3E9),
    ink = Color(0xFF11303B), muted = Color(0xFF587080), line = Color(0xFFCBD5DC),
    tag = Color(0xFFF2C230), tagInk = Color(0xFF2A2000), ok = Color(0xFF1F8A5B),
    onInk = Color(0xFFF6F8FA),
)

val DarkPalette = Palette(
    bg = Color(0xFF0F1A20), surface = Color(0xFF17252D), highlight = Color(0xFF22353F),
    ink = Color(0xFFE3EDF1), muted = Color(0xFF8CA3AE), line = Color(0xFF2B3E48),
    tag = Color(0xFFE3B520), tagInk = Color(0xFF241B00), ok = Color(0xFF4CC38A),
    onInk = Color(0xFF0F1A20),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun NetraTheme(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) DarkPalette else LightPalette
    val scheme = lightColorScheme(
        primary = p.ink,
        onPrimary = p.onInk,
        background = p.bg,
        onBackground = p.ink,
        surface = p.surface,
        onSurface = p.ink,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
