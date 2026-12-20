package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

val AuraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun buildAuraColorScheme(
    accentColor: Color,
    isDark: Boolean,
    isPrivate: Boolean
): ColorScheme {
    if (isPrivate) {
        return darkColorScheme(
            primary = PrivateAccent,
            onPrimary = PrivateOnAccent,
            primaryContainer = PrivateContainer,
            onPrimaryContainer = PrivateOnSurface,
            secondary = PrivateAccent,
            onSecondary = PrivateOnAccent,
            secondaryContainer = PrivateSurfaceVariant,
            onSecondaryContainer = PrivateOnSurface,
            background = PrivateBackground,
            onBackground = PrivateOnSurface,
            surface = PrivateSurface,
            onSurface = PrivateOnSurface,
            surfaceVariant = PrivateSurfaceVariant,
            onSurfaceVariant = PrivateOnSurfaceVariant,
            surfaceContainerLowest = Color(0xFF0E0E14),
            surfaceContainerLow = PrivateBackground,
            surfaceContainer = PrivateSurface,
            surfaceContainerHigh = PrivateSurfaceVariant,
            surfaceContainerHighest = Color(0xFF323246),
            outline = PrivateOutline,
            outlineVariant = Color(0xFF2B283E),
            error = DangerRed,
            onError = Color.White
        )
    }

    return if (isDark) {
        val softPrimary = lerp(accentColor, Color.White, 0.25f)
        val primaryContainer = lerp(AuraDarkSurface, accentColor, 0.28f)
        val tintedSurface = lerp(AuraDarkSurface, accentColor, 0.05f)
        darkColorScheme(
            primary = softPrimary,
            onPrimary = Color(0xFF08101C),
            primaryContainer = primaryContainer,
            onPrimaryContainer = Color(0xFFEAF2FF),
            secondary = lerp(accentColor, Color(0xFF94A3B8), 0.35f),
            onSecondary = Color(0xFF08101C),
            secondaryContainer = lerp(AuraDarkSurfaceVariant, accentColor, 0.14f),
            onSecondaryContainer = AuraDarkOnSurface,
            background = AuraDarkBackground,
            onBackground = AuraDarkOnSurface,
            surface = tintedSurface,
            onSurface = AuraDarkOnSurface,
            surfaceVariant = AuraDarkSurfaceVariant,
            onSurfaceVariant = AuraDarkOnSurfaceVariant,
            surfaceContainerLowest = Color(0xFF090C13),
            surfaceContainerLow = AuraDarkBackground,
            surfaceContainer = tintedSurface,
            surfaceContainerHigh = lerp(AuraDarkSurfaceVariant, accentColor, 0.08f),
            surfaceContainerHighest = lerp(AuraDarkSurfaceVariant, accentColor, 0.14f),
            outline = AuraDarkOutline,
            outlineVariant = AuraDarkOutlineVariant,
            error = DangerRed,
            onError = Color.White
        )
    } else {
        val primaryContainer = lerp(Color.White, accentColor, 0.14f)
        val tintedBg = lerp(AuraLightBackground, accentColor, 0.025f)
        val tintedVariant = lerp(AuraLightSurfaceVariant, accentColor, 0.06f)
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = lerp(accentColor, Color(0xFF0F172A), 0.45f),
            secondary = lerp(accentColor, Color(0xFF475569), 0.35f),
            onSecondary = Color.White,
            secondaryContainer = tintedVariant,
            onSecondaryContainer = AuraLightOnSurface,
            background = tintedBg,
            onBackground = AuraLightOnSurface,
            surface = AuraLightSurface,
            onSurface = AuraLightOnSurface,
            surfaceVariant = tintedVariant,
            onSurfaceVariant = AuraLightOnSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tintedBg,
            surfaceContainer = AuraLightSurface,
            surfaceContainerHigh = lerp(AuraLightSurface, accentColor, 0.06f),
            surfaceContainerHighest = lerp(AuraLightSurfaceVariant, accentColor, 0.09f),
            outline = AuraLightOutline,
            outlineVariant = AuraLightOutlineVariant,
            error = DangerRed,
            onError = Color.White
        )
    }
}

@Composable
fun AuraTheme(
    accentColor: Color = Color(0xFF1A73E8),
    darkTheme: Boolean = isSystemInDarkTheme(),
    isPrivate: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = buildAuraColorScheme(
        accentColor = accentColor,
        isDark = darkTheme,
        isPrivate = isPrivate
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AuraShapes,
        content = content
    )
}
