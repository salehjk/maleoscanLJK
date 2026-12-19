package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

val LocalMaleoDarkTheme = staticCompositionLocalOf { true }

private val MaleoLightColorScheme = lightColorScheme(
    primary = MaleoElectricBlue,
    onPrimary = MaleoWhite,
    primaryContainer = MaleoNavyContainer,
    onPrimaryContainer = MaleoNavy,
    secondary = MaleoGold,
    onSecondary = MaleoNavy,
    secondaryContainer = MaleoGoldContainerLight,
    onSecondaryContainer = Color(0xFF4A3100),
    tertiary = MaleoGreen,
    onTertiary = MaleoWhite,
    tertiaryContainer = MaleoGreenContainerLight,
    onTertiaryContainer = Color(0xFF064026),
    background = MaleoOffWhite,
    onBackground = MaleoTextDark,
    surface = MaleoWhite,
    onSurface = MaleoTextDark,
    surfaceVariant = MaleoSurfaceVariantLight,
    onSurfaceVariant = MaleoTextMutedLight,
    outline = MaleoOutlineLight,
    error = StatusSalah,
    onError = MaleoWhite
)

private val MaleoDarkColorScheme = darkColorScheme(
    primary = MaleoSkyGlow,
    onPrimary = MaleoNavyDarkBg,
    primaryContainer = MaleoNavyMid,
    onPrimaryContainer = Color(0xFFE6F0FF),
    secondary = MaleoGoldBright,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = MaleoGoldContainerDark,
    onSecondaryContainer = MaleoGoldBright,
    tertiary = MaleoGreenBright,
    onTertiary = Color(0xFF032818),
    tertiaryContainer = MaleoGreenContainerDark,
    onTertiaryContainer = MaleoGreenBright,
    background = MaleoNavyDarkBg,
    onBackground = MaleoTextLight,
    surface = MaleoNavyDarkSurface,
    onSurface = MaleoTextLight,
    surfaceVariant = MaleoNavyDarkElevated,
    onSurfaceVariant = MaleoTextMutedDark,
    outline = MaleoOutlineDark,
    error = Color(0xFFFF6B6D),
    onError = Color(0xFF3E0607)
)

private val MaleoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaleoScanTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) MaleoDarkColorScheme else MaleoLightColorScheme

    CompositionLocalProvider(LocalMaleoDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MaleoShapes,
            content = content
        )
    }
}
