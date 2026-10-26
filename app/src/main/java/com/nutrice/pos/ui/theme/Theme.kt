package com.nutrice.pos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** Brand colours taken from the Nutrice logo and menu boards. */
object Nutrice {
    val Purple = Color(0xFF6B2A8F)
    val PurpleDeep = Color(0xFF4E1B6B)
    val Plum = Color(0xFF2A0E3D)
    val Mango = Color(0xFFF6A821)
    val MangoShadow = Color(0xFFC9820F)
    val Pink = Color(0xFFE5407F)
    val Cream = Color(0xFFFFF9F2)
    val Lilac = Color(0xFFF3E8F8)
    val Line = Color(0xFFE6D6EF)
    val Ink = Color(0xFF24122F)
    val Muted = Color(0xFF6E5A7B)
    val OnPlum = Color(0xFFE9DDF0)
    val Danger = Color(0xFFA61E4D)
    val DangerSoft = Color(0xFFFCE4EC)
    /** "Few left" text, softer than [Danger]'s out of stock. */
    val LowStock = Color(0xFFB3261E)
    /** Tile or row already in the bill. */
    val MangoTint = Color(0xFFFFF6E6)
    // status pairs: background, then the text that sits on it
    val Warning = Color(0xFFFFF1D6)
    val OnWarning = Color(0xFF7A4B00)
    val Info = Color(0xFFE4ECFF)
    val OnInfo = Color(0xFF1F3F9E)
    val Success = Color(0xFFE8F6EE)
    val OnSuccess = Color(0xFF1E6B3E)
}

private val Colors = lightColorScheme(
    primary = Nutrice.Purple,
    onPrimary = Color.White,
    secondary = Nutrice.Mango,
    onSecondary = Nutrice.Plum,
    tertiary = Nutrice.Pink,
    background = Nutrice.Cream,
    onBackground = Nutrice.Ink,
    surface = Color.White,
    onSurface = Nutrice.Ink,
    surfaceVariant = Nutrice.Lilac,
    onSurfaceVariant = Nutrice.Muted,
    outline = Nutrice.Line,
    error = Nutrice.Danger,
)

// shortcut: system font for now, bundle Baloo 2 + Inter in res/font before release
@Composable
fun NutriceTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalReduceMotion provides rememberReduceMotion()) {
        MaterialTheme(colorScheme = Colors, content = content)
    }
}
