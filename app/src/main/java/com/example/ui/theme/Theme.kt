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

private val MealCraftLightColorScheme = lightColorScheme(
    primary = OlivePrimary,
    onPrimary = Color.White,
    primaryContainer = SageSoft,
    onPrimaryContainer = OliveDeep,
    secondary = AmberWarm,
    onSecondary = Color.White,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Color(0xFF5A330B),
    tertiary = BotanicalTeal,
    onTertiary = Color.White,
    tertiaryContainer = BotanicalTealSoft,
    onTertiaryContainer = Color(0xFF13442F),
    background = WarmCream,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = WarmOutline,
    error = BerryRose,
    onError = Color.White,
    errorContainer = BerryRoseSoft,
    onErrorContainer = BerryRose
)

private val MealCraftDarkColorScheme = darkColorScheme(
    primary = OliveDarkPrimary,
    onPrimary = Color(0xFF1B2905),
    primaryContainer = Color(0xFF334912),
    onPrimaryContainer = SageSoft,
    secondary = Color(0xFFE09E56),
    onSecondary = Color(0xFF2E1802),
    secondaryContainer = Color(0xFF4D2E0E),
    onSecondaryContainer = AmberSoft,
    tertiary = Color(0xFF6BC49B),
    onTertiary = Color(0xFF0A3321),
    tertiaryContainer = Color(0xFF1A4D37),
    onTertiaryContainer = BotanicalTealSoft,
    background = OliveDarkBg,
    onBackground = CreamTextLight,
    surface = OliveDarkSurface,
    onSurface = CreamTextLight,
    surfaceVariant = OliveDarkCard,
    onSurfaceVariant = Color(0xFFB5B9AA),
    outline = Color(0xFF424A37),
    error = Color(0xFFE48484),
    onError = Color(0xFF3B0E0E)
)

val MealCraftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MealCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MealCraftDarkColorScheme else MealCraftLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MealCraftTypography,
        shapes = MealCraftShapes,
        content = content
    )
}
