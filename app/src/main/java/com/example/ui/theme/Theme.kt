package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.ThemeMode

private val LightColors = lightColorScheme(
    primary = PrussianBlue,
    onPrimary = OnPrussianBlue,
    primaryContainer = PrussianContainer,
    onPrimaryContainer = OnPrussianContainer,
    secondary = AmberOchre,
    onSecondary = OnAmberOchre,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = SageGreen,
    onTertiary = OnSageGreen,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    error = EditorialError,
    onError = OnEditorialError,
    errorContainer = EditorialErrorContainer,
    onErrorContainer = OnEditorialErrorContainer,
    background = AlabasterBackground,
    onBackground = InkOnSurface,
    surface = PaperSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = SurfaceMuted,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = Color(0xFFDCE1EA),
    outline = HairlineOutline,
    outlineVariant = HairlineVariant,
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = CharcoalBackground,
    onBackground = CharcoalOnSurface,
    surface = CharcoalSurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = CharcoalSurfaceMuted,
    onSurfaceVariant = CharcoalInkMuted,
    surfaceContainerLowest = Color(0xFF0E1014),
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceMuted,
    surfaceContainerHigh = CharcoalSurfaceHigh,
    surfaceContainerHighest = Color(0xFF39404E),
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutlineVariant,
)

data class GenderPalette(
    val derText: Color,
    val derBg: Color,
    val dieText: Color,
    val dieBg: Color,
    val dasText: Color,
    val dasBg: Color,
)

val LocalGenderPalette = staticCompositionLocalOf {
    GenderPalette(
        derText = GenderDerLight,
        derBg = GenderDerBgLight,
        dieText = GenderDieLight,
        dieBg = GenderDieBgLight,
        dasText = GenderDasLight,
        dasBg = GenderDasBgLight,
    )
}

val SprachWegShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SprachWegTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColors else LightColors
    val genderPalette = if (isDark) {
        GenderPalette(
            derText = GenderDerDark,
            derBg = GenderDerBgDark,
            dieText = GenderDieDark,
            dieBg = GenderDieBgDark,
            dasText = GenderDasDark,
            dasBg = GenderDasBgDark,
        )
    } else {
        GenderPalette(
            derText = GenderDerLight,
            derBg = GenderDerBgLight,
            dieText = GenderDieLight,
            dieBg = GenderDieBgLight,
            dasText = GenderDasLight,
            dasBg = GenderDasBgLight,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalGenderPalette provides genderPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SprachWegTypography,
            shapes = SprachWegShapes,
            content = content,
        )
    }
}
