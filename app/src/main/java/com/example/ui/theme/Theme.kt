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

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF00381E),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = GoldSecondaryDark,
    onSecondary = Color(0xFF3E2900),
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = SlateTealTertiaryDark,
    onTertiary = Color(0xFF00363E),
    tertiaryContainer = SlateTealContainerDark,
    background = DarkBackground,
    onBackground = Color(0xFFE5ECE7),
    surface = DarkSurface,
    onSurface = Color(0xFFE5ECE7),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB5C2B9),
    outline = OutlineDark,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF560000)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = GoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = OnGoldContainerLight,
    tertiary = SlateTealTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SlateTealContainerLight,
    background = IvoryBackground,
    onBackground = Color(0xFF152019),
    surface = PureSurface,
    onSurface = Color(0xFF152019),
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Color(0xFF4A594F),
    outline = OutlineLight,
    error = ExpenseCrimson,
    onError = Color.White
)

private val MuYuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MuYuGrupTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MuYuTypography,
        shapes = MuYuShapes,
        content = content
    )
}
