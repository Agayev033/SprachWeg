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
    primary = WarmTerracotta,
    onPrimary = OnWarmTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = HoneyAmber,
    onSecondary = OnHoneyAmber,
    secondaryContainer = HoneyContainer,
    onSecondaryContainer = OnHoneyContainer,
    tertiary = CalmSage,
    onTertiary = OnCalmSage,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    error = WarmError,
    onError = OnWarmError,
    errorContainer = WarmErrorContainer,
    onErrorContainer = OnWarmErrorContainer,
    background = LinenBackground,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = SandSurfaceMuted,
    onSurfaceVariant = UmberInkMuted,
    surfaceContainerLowest = CreamSurface,
    surfaceContainerLow = Color(0xFFFAF3EA),
    surfaceContainer = SandSurfaceMuted,
    surfaceContainerHigh = SandSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDFD2C3),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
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
    background = WalnutBackground,
    onBackground = WalnutOnSurface,
    surface = WalnutSurface,
    onSurface = WalnutOnSurface,
    surfaceVariant = WalnutSurfaceMuted,
    onSurfaceVariant = WalnutInkMuted,
    surfaceContainerLowest = Color(0xFF120E0B),
    surfaceContainerLow = WalnutSurface,
    surfaceContainer = WalnutSurfaceMuted,
    surfaceContainerHigh = WalnutSurfaceHigh,
    surfaceContainerHighest = Color(0xFF42362D),
    outline = WalnutOutline,
    outlineVariant = WalnutOutlineVariant,
)

private val PureBlackColors = darkColorScheme(
    primary = BlackPrimary,
    onPrimary = BlackOnPrimary,
    primaryContainer = BlackPrimaryContainer,
    onPrimaryContainer = BlackOnPrimaryContainer,
    secondary = BlackSecondary,
    onSecondary = BlackOnSecondary,
    secondaryContainer = BlackSecondaryContainer,
    onSecondaryContainer = BlackOnSecondaryContainer,
    tertiary = BlackTertiary,
    onTertiary = BlackOnTertiary,
    tertiaryContainer = BlackTertiaryContainer,
    onTertiaryContainer = BlackOnTertiaryContainer,
    error = BlackError,
    onError = BlackOnError,
    errorContainer = BlackErrorContainer,
    onErrorContainer = BlackOnErrorContainer,
    background = AmoledBackground,
    onBackground = AmoledOnSurface,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceMuted,
    onSurfaceVariant = AmoledInkMuted,
    surfaceContainerLowest = AmoledBackground,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledSurfaceMuted,
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B241F),
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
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

val LocalIsPureBlack = staticCompositionLocalOf { false }

val SprachWegShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SprachWegTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isPureBlack = themeMode == ThemeMode.BLACK
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.BLACK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = when {
        isPureBlack -> PureBlackColors
        isDark -> DarkColors
        else -> LightColors
    }
    val genderPalette = when {
        isPureBlack -> GenderPalette(
            derText = GenderDerBlack,
            derBg = GenderDerBgBlack,
            dieText = GenderDieBlack,
            dieBg = GenderDieBgBlack,
            dasText = GenderDasBlack,
            dasBg = GenderDasBgBlack,
        )
        isDark -> GenderPalette(
            derText = GenderDerDark,
            derBg = GenderDerBgDark,
            dieText = GenderDieDark,
            dieBg = GenderDieBgDark,
            dasText = GenderDasDark,
            dasBg = GenderDasBgDark,
        )
        else -> GenderPalette(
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
            @Suppress("DEPRECATION")
            if (isPureBlack) {
                window.statusBarColor = android.graphics.Color.BLACK
                window.navigationBarColor = android.graphics.Color.BLACK
                window.decorView.setBackgroundColor(android.graphics.Color.BLACK)
            } else {
                window.decorView.setBackgroundColor(
                    if (isDark) android.graphics.Color.parseColor("#16120F")
                    else android.graphics.Color.parseColor("#FBF6EF")
                )
            }
        }
    }

    CompositionLocalProvider(
        LocalGenderPalette provides genderPalette,
        LocalIsPureBlack provides isPureBlack,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SprachWegTypography,
            shapes = SprachWegShapes,
            content = content,
        )
    }
}
