package com.nutrice.pos.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val first = a.luminance()
        val second = b.luminance()
        return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
    }

    @Test
    fun lightAndDarkThemesKeepTextAndControlBoundariesReadable() {
        listOf("Light" to LightColors, "Dark" to DarkColors).forEach { (name, colors) ->
            val textPairs = listOf(
                colors.onSurface to colors.surface,
                colors.onSurfaceVariant to colors.surface,
                colors.onSurfaceVariant to colors.background,
                colors.onSurfaceVariant to colors.surfaceVariant,
                colors.onPrimary to colors.primary,
                colors.onPrimaryContainer to colors.primaryContainer,
                colors.onSecondary to colors.secondary,
                colors.onSecondaryContainer to colors.secondaryContainer,
                colors.error to colors.surface,
                colors.onErrorContainer to colors.errorContainer,
                colors.primary to colors.surface,
                colors.primary to colors.surfaceVariant,
                Nutrice.OnPlum to Nutrice.Plum,
                Nutrice.Plum to Nutrice.Mango,
            )
            textPairs.forEach { (foreground, background) ->
                val ratio = contrast(foreground, background)
                assertTrue("$name text contrast $ratio: $foreground on $background", ratio >= 4.5f)
            }
            assertTrue("$name outlined control contrast", contrast(colors.outline, colors.surface) >= 3f)
        }
    }
}
