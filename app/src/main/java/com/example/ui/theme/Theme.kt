package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HitzJamzDarkScheme = darkColorScheme(
    primary = MoltenGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldWash,
    onPrimaryContainer = BrightGold,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedCard,
    onSecondaryContainer = IvoryText,
    tertiary = EmeraldWhatsApp,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = MutedSilver,
    outline = SubtleDivider,
    outlineVariant = BorderGoldSubtle,
    error = CrimsonLive,
    onError = PureWhite
)

private val HitzJamzLightScheme = lightColorScheme(
    primary = DeepBronzeGold,
    onPrimary = PureWhite,
    primaryContainer = BrightGold,
    onPrimaryContainer = ObsidianBlack,
    secondary = ObsidianBlack,
    onSecondary = PureWhite,
    background = PureWhite,
    onBackground = ObsidianBlack,
    surface = IvoryText,
    onSurface = ObsidianBlack,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE7E5E4),
    onSurfaceVariant = CharcoalSurface
)

val HitzJamzShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HitzJamzTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HitzJamzDarkScheme else HitzJamzLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HitzJamzTypography,
        shapes = HitzJamzShapes,
        content = content
    )
}
