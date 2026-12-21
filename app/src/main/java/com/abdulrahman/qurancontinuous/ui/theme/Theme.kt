package com.abdulrahman.qurancontinuous.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.abdulrahman.qurancontinuous.R

@Immutable
data class MonochromePalette(
    val background: Color,
    val text: Color,
    val surface: Color,
    val border: Color,
    val muted: Color,
    val bismillah: Color,
    val isDark: Boolean
)

val DarkMonochrome = MonochromePalette(
    background = Color(0xFF000000),
    text = Color(0xFFF2F2F2),
    surface = Color(0xFF161616),
    border = Color(0xFF282828),
    muted = Color(0xFF9C9C9C),
    bismillah = Color(0xFFE6CE82),
    isDark = true
)

val LightMonochrome = MonochromePalette(
    background = Color(0xFFFFFFFF),
    text = Color(0xFF111111),
    surface = Color(0xFFF5F5F5),
    border = Color(0xFFE5E5E5),
    muted = Color(0xFF666666),
    bismillah = Color(0xFF8F701E),
    isDark = false
)

fun paletteFor(isDark: Boolean): MonochromePalette =
    if (isDark) DarkMonochrome else LightMonochrome

/** Single certified KFGQPC Uthmanic Script HAFS font bundled locally. */
val UthmanicFontFamily = FontFamily(
    Font(R.font.uthmanic_hafs)
)

@Composable
fun QuranTheme(
    isDarkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(isDarkTheme)
    val colorScheme = if (isDarkTheme) {
        darkColorScheme(
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            primary = palette.text,
            onPrimary = palette.background,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            primary = palette.text,
            onPrimary = palette.background,
            outline = palette.border
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
