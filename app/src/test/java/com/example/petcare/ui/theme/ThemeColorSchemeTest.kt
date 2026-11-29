package com.example.petcare.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorSchemeTest {

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = maxOf(fg.luminance(), bg.luminance())
        val l2 = minOf(fg.luminance(), bg.luminance())
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    @Test
    fun `darkColorScheme uses white text across display and container roles`() {
        assertEquals(Color.White, DarkColorScheme.onPrimary)
        assertEquals(Color.White, DarkColorScheme.onSecondary)
        assertEquals(Color.White, DarkColorScheme.onTertiary)
        assertEquals(Color.White, DarkColorScheme.onBackground)
        assertEquals(Color.White, DarkColorScheme.onSurface)
        assertEquals(Color.White, DarkColorScheme.onPrimaryContainer)
        assertEquals(Color.White, DarkColorScheme.onSecondaryContainer)
        assertEquals(Color.White, DarkColorScheme.onTertiaryContainer)
        assertEquals(Color.White, DarkColorScheme.onError)
        assertEquals(Color.White, DarkColorScheme.onErrorContainer)
        assertTrue(DarkColorScheme.onSurfaceVariant.luminance() > 0.55f)
    }

    @Test
    fun `darkColorScheme shifts accent and pastel containers to blue with accessible white text`() {
        val blueRoles = listOf(
            DarkColorScheme.primary,
            DarkColorScheme.primaryContainer,
            DarkColorScheme.secondary,
            DarkColorScheme.secondaryContainer,
            DarkColorScheme.tertiary,
            DarkColorScheme.tertiaryContainer,
        )
        blueRoles.forEach { color ->
            assertTrue("Expected blue channel > green channel for $color", color.blue > color.green)
            assertTrue("Expected blue channel > red channel for $color", color.blue > color.red)
        }

        assertTrue(contrastRatio(DarkColorScheme.onPrimary, DarkColorScheme.primary) >= 4.5f)
        assertTrue(contrastRatio(DarkColorScheme.onPrimaryContainer, DarkColorScheme.primaryContainer) >= 7.0f)
        assertTrue(contrastRatio(DarkColorScheme.onSecondaryContainer, DarkColorScheme.secondaryContainer) >= 7.0f)
        assertTrue(contrastRatio(DarkColorScheme.onSurface, DarkColorScheme.surface) >= 12.0f)
        assertEquals(BlueAccentDark, DarkColorScheme.accentText)
        assertTrue(contrastRatio(DarkColorScheme.accentText, DarkColorScheme.background) >= 4.5f)
        assertTrue(contrastRatio(DarkColorScheme.accentText, DarkColorScheme.surface) >= 4.5f)
    }

    @Test
    fun `lightColorScheme preserves original green palette`() {
        assertEquals(GreenPrimary, LightColorScheme.primary)
        assertEquals(GreenPrimary, LightColorScheme.accentText)
        assertEquals(Color.White, LightColorScheme.onPrimary)
        assertEquals(GreenLight, LightColorScheme.primaryContainer)
        assertEquals(GreenPrimary, LightColorScheme.onPrimaryContainer)
        assertEquals(GreenLight, LightColorScheme.secondaryContainer)
        assertEquals(BackgroundLight, LightColorScheme.background)
        assertEquals(TextPrimary, LightColorScheme.onBackground)
    }
}

