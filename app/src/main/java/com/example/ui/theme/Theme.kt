package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BakirKhataLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = MintSecondary,
    onSecondary = MintOnSecondary,
    secondaryContainer = MintSecondaryContainer,
    onSecondaryContainer = MintOnSecondaryContainer,
    tertiary = GoldTertiary,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = GoldTertiaryContainer,
    onTertiaryContainer = GoldOnTertiaryContainer,
    background = SurfaceBackground,
    onBackground = OnSurfaceDark,
    surface = SurfaceWhite,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantTint,
    onSurfaceVariant = OnSurfaceMuted,
    surfaceContainerLow = SurfaceContainerLow,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
    error = CreditRed,
    onError = EmeraldOnPrimary,
    errorContainer = CreditRedContainer,
    onErrorContainer = CreditOnRedContainer
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BakirKhataTheme(
    content: @Composable () -> Unit
) {
    // Always use our high-contrast Green & White shopkeeper theme as explicitly requested
    MaterialTheme(
        colorScheme = BakirKhataLightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
