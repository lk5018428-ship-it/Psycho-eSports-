package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PsychoMonochromeColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = VoidBlack,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = PureWhite,
    secondary = SoftWhite,
    onSecondary = VoidBlack,
    secondaryContainer = SlateSurface,
    onSecondaryContainer = PureWhite,
    tertiary = SilverText,
    onTertiary = VoidBlack,
    background = MatteBlack,
    onBackground = PureWhite,
    surface = ObsidianCard,
    onSurface = PureWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SilverText,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = MatteBlack,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = SlateSurface,
    outline = StrongBorder,
    outlineVariant = CrispBorder,
    error = PureWhite,
    onError = VoidBlack,
    errorContainer = SlateSurface,
    onErrorContainer = PureWhite
)

private val PsychoShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun PsychoEsportsTheme(
    content: @Composable () -> Unit
) {
    // Strictly pure Black & White theme; dynamic color intentionally disabled to preserve brand mandate
    MaterialTheme(
        colorScheme = PsychoMonochromeColorScheme,
        typography = Typography,
        shapes = PsychoShapes,
        content = content
    )
}
