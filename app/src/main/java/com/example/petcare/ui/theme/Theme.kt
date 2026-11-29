package com.example.petcare.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

internal val DarkColorScheme = darkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = Color.White,
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = Color.White,
    secondary = BlueSecondaryDark,
    onSecondary = Color.White,
    secondaryContainer = BlueSecondaryContainerDark,
    onSecondaryContainer = Color.White,
    tertiary = BlueTertiaryDark,
    onTertiary = Color.White,
    tertiaryContainer = BlueTertiaryContainerDark,
    onTertiaryContainer = Color.White,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF0E1420),
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = Color(0xFF172133),
    surfaceContainerHigh = Color(0xFF1D2940),
    surfaceContainerHighest = Color(0xFF24334F),
    outline = BorderDark,
    outlineVariant = Color(0xFF243450),
    error = RedError,
    onError = Color.White,
    errorContainer = RedErrorDarkContainer,
    onErrorContainer = Color.White,
)

val ColorScheme.accentText: Color
    get() = if (background.luminance() < 0.5f) BlueAccentDark else primary

internal val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GreenLight,
    onPrimaryContainer = GreenPrimary,
    secondary = GreenLight,
    onSecondary = TextPrimary,
    secondaryContainer = GreenLight,
    onSecondaryContainer = TextPrimary,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = Color.White,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF0F4EE),
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFDF9),
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = RedError,
    onError = Color.White,
    errorContainer = RedErrorLight,
    onErrorContainer = RedError,
)

@Composable
fun PetCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
