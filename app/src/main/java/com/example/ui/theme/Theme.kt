package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val NocturneDarkColorScheme = darkColorScheme(
    primary = AmberLuminous,
    onPrimary = OnAmber,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberBright,
    secondary = SkyMoonlight,
    onSecondary = ObsidianVoid,
    secondaryContainer = SkyMoonlightContainer,
    onSecondaryContainer = SkyMoonlight,
    tertiary = IndigoNight,
    onTertiary = ObsidianVoid,
    tertiaryContainer = IndigoNightContainer,
    onTertiaryContainer = IndigoNight,
    background = ObsidianBase,
    onBackground = TextIvory,
    surface = ObsidianSurface,
    onSurface = TextIvory,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSilver,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianCardElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = ErrorCoral,
    onError = ObsidianVoid
)

private val NocturneLightColorScheme = lightColorScheme(
    primary = LightAmber,
    onPrimary = AlabasterSurface,
    primaryContainer = LightAmberContainer,
    onPrimaryContainer = LightInk,
    secondary = ColorTokens.LightSky,
    onSecondary = AlabasterSurface,
    secondaryContainer = ColorTokens.LightSkyBg,
    onSecondaryContainer = LightInk,
    background = AlabasterBg,
    onBackground = LightInk,
    surface = AlabasterSurface,
    onSurface = LightInk,
    surfaceVariant = AlabasterCard,
    onSurfaceVariant = LightInkMuted,
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterCard,
    outline = AlabasterOutline,
    outlineVariant = AlabasterCard,
    error = ErrorCoral,
    onError = AlabasterSurface
)

private object ColorTokens {
    val LightSky = androidx.compose.ui.graphics.Color(0xFF0B6FA4)
    val LightSkyBg = androidx.compose.ui.graphics.Color(0xFFD8F0FC)
}

val NocturneShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NocturneTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NocturneDarkColorScheme
        else -> NocturneLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = NocturneTypography,
        shapes = NocturneShapes,
        content = content
    )
}
