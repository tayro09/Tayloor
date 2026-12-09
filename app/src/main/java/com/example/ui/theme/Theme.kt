package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TailorLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color.White,
    primaryContainer = NavyLight,
    onPrimaryContainer = CreamBackground,
    secondary = GoldPrimary,
    onSecondary = NavyDeep,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldDark,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = EmeraldSuccess,
    error = BurgundyAlert,
    onError = Color.White,
    errorContainer = BurgundySoft,
    onErrorContainer = BurgundyAlert,
    background = CreamBackground,
    onBackground = NavyDeep,
    surface = CreamSurface,
    onSurface = NavyDeep,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = MutedNavyText,
    outline = OutlineWarm
)

private val TailorDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = NavyDeep,
    primaryContainer = NavyLight,
    onPrimaryContainer = CreamTextLight,
    secondary = GoldSoft,
    onSecondary = NavyDeep,
    secondaryContainer = Color(0xFF3F3416),
    onSecondaryContainer = GoldSoft,
    tertiary = Color(0xFF56C290),
    onTertiary = DarkSlateBg,
    tertiaryContainer = Color(0xFF173D2B),
    onTertiaryContainer = EmeraldSoft,
    error = Color(0xFFEF6A7E),
    onError = Color(0xFF3E060F),
    errorContainer = Color(0xFF5D1320),
    onErrorContainer = BurgundySoft,
    background = DarkSlateBg,
    onBackground = CreamTextLight,
    surface = DarkSlateSurface,
    onSurface = CreamTextLight,
    surfaceVariant = DarkSlateSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    outline = OutlineDark
)

val TailorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TailorProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TailorDarkColorScheme else TailorLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TailorTypography,
        shapes = TailorShapes,
        content = content
    )
}
