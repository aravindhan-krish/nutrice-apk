package com.nutrice.pos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

private val LocalDark = staticCompositionLocalOf { false }

/** Fixed brand colours and semantic surfaces shared by every screen. */
object Nutrice {
    val Purple = Color(0xFF6B2A8F)
    val Plum = Color(0xFF2A0E3D)
    val Mango = Color(0xFFF6A821)
    val MangoShadow = Color(0xFFC9820F)
    val Pink = Color(0xFFE5407F)
    val OnPlum = Color(0xFFE9DDF0)
    val Surface: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
    val Cream: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
    val Ink: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
    val Muted: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val PurpleDeep: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary
    val Lilac: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceVariant
    val Line: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant
    val Danger: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.error
    val DangerSoft: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFF492333) else Color(0xFFFCE4EC)
    val LowStock: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFFFFB4AB) else Color(0xFFB3261E)
    val MangoTint: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFF3C2C18) else Color(0xFFFFF6E6)
    val Warning: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFF3C2C18) else Color(0xFFFFF1D6)
    val OnWarning: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFFFFD993) else Color(0xFF7A4B00)
    val Info: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFF202E4B) else Color(0xFFE4ECFF)
    val OnInfo: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFFB7CEFF) else Color(0xFF1F3F9E)
    val Success: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFF18382A) else Color(0xFFE8F6EE)
    val OnSuccess: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Color(0xFFB2ECCA) else Color(0xFF1E6B3E)
}

internal val LightColors = lightColorScheme(
    primary = Nutrice.Purple, onPrimary = Color.White,
    secondary = Nutrice.Mango, onSecondary = Nutrice.Plum,
    background = Color(0xFFFFF9F2), onBackground = Color(0xFF24122F),
    surface = Color.White, onSurface = Color(0xFF24122F),
    surfaceVariant = Color(0xFFF3E8F8), onSurfaceVariant = Color(0xFF6E5A7B),
    outline = Color(0xFF8B7896), outlineVariant = Color(0xFFE6D6EF),
    primaryContainer = Color(0xFFF3E8F8), onPrimaryContainer = Nutrice.Plum,
    secondaryContainer = Color(0xFFFFF1D6), onSecondaryContainer = Nutrice.Plum,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF9F2),
    surfaceContainer = Color(0xFFF8F1F8), surfaceContainerHigh = Color(0xFFF3E8F8),
    surfaceContainerHighest = Color(0xFFEDE0F1), surfaceTint = Nutrice.Purple,
    error = Color(0xFFA61E4D), onError = Color.White,
    errorContainer = Color(0xFFFCE4EC), onErrorContainer = Color(0xFF791336),
)
internal val DarkColors = darkColorScheme(
    primary = Color(0xFFDFB6F4), onPrimary = Color(0xFF341045),
    secondary = Nutrice.Mango, onSecondary = Nutrice.Plum,
    background = Color(0xFF17131B), onBackground = Color(0xFFF2EAF4),
    surface = Color(0xFF211B26), onSurface = Color(0xFFF2EAF4),
    surfaceVariant = Color(0xFF332A3A), onSurfaceVariant = Color(0xFFC9BACF),
    outline = Color(0xFF9F8DA8), outlineVariant = Color(0xFF5B4D64),
    primaryContainer = Color(0xFF493153), onPrimaryContainer = Color(0xFFF3D9FF),
    secondaryContainer = Color(0xFF3C2C18), onSecondaryContainer = Color(0xFFFFD993),
    surfaceContainerLowest = Color(0xFF120F16), surfaceContainerLow = Color(0xFF211B26),
    surfaceContainer = Color(0xFF28212E), surfaceContainerHigh = Color(0xFF332A3A),
    surfaceContainerHighest = Color(0xFF3E3445), surfaceTint = Color(0xFFDFB6F4),
    error = Color(0xFFFFB1C8), onError = Color(0xFF5C1530),
    errorContainer = Color(0xFF492333), onErrorContainer = Color(0xFFFFD9E3),
)
private val Type = Typography(
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
)

private val Shape = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun NutriceTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalDark provides dark, LocalReduceMotion provides rememberReduceMotion()) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = Type, shapes = Shape) {
            Surface(color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}
