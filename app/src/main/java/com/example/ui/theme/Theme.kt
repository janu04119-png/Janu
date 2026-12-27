package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = CobaltOnPrimary,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = TealSecondary,
    onSecondary = TealOnSecondary,
    secondaryContainer = TealContainer,
    onSecondaryContainer = TealOnContainer,
    tertiary = SlateTertiary,
    onTertiary = SlateOnTertiary,
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = CrispSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = HairlineOutline,
    outlineVariant = HairlineSubtle,
    error = ErrorCrimson,
    errorContainer = ErrorCrimsonContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = CobaltOnPrimaryDark,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = CobaltOnContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = TealOnSecondaryDark,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealOnContainerDark,
    tertiary = InkPrimaryDark,
    onTertiary = NavyBgDark,
    background = NavyBgDark,
    onBackground = InkPrimaryDark,
    surface = NavySurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = NavySurfaceVariantDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = NavyOutlineDark,
    outlineVariant = NavyOutlineSubtleDark,
    error = ErrorCrimsonContainer,
    errorContainer = ErrorCrimson,
)

val QrCredsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun QrCredsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QrCredsTypography,
        shapes = QrCredsShapes,
        content = content,
    )
}
