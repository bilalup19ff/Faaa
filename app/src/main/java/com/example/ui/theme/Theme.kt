package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val RewardPeLightColorScheme = lightColorScheme(
    primary = RewardPePrimary,
    onPrimary = Color.White,
    primaryContainer = RewardPePrimaryContainer,
    onPrimaryContainer = RewardPeOnPrimaryContainer,
    secondary = RewardPeSecondary,
    onSecondary = Color.White,
    secondaryContainer = RewardPeSecondaryContainer,
    onSecondaryContainer = RewardPeOnSecondaryContainer,
    tertiary = RewardPeAccentGold,
    onTertiary = RewardPeTextPrimaryLight,
    tertiaryContainer = RewardPeAccentGoldContainer,
    onTertiaryContainer = RewardPeTextPrimaryLight,
    background = RewardPeBackgroundLight,
    onBackground = RewardPeTextPrimaryLight,
    surface = RewardPeSurfaceLight,
    onSurface = RewardPeTextPrimaryLight,
    surfaceVariant = RewardPeSurfaceVariantLight,
    onSurfaceVariant = RewardPeTextSecondaryLight,
    outline = RewardPeOutlineLight,
    error = RewardPeError,
    onError = Color.White
)

private val RewardPeDarkColorScheme = darkColorScheme(
    primary = RewardPePrimaryDarkTheme,
    onPrimary = Color(0xFF1D0050),
    primaryContainer = RewardPePrimaryContainerDark,
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = RewardPeSecondaryDarkTheme,
    onSecondary = Color(0xFF2E0059),
    secondaryContainer = Color(0xFF3E1968),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = RewardPeAccentGold,
    onTertiary = RewardPeTextPrimaryLight,
    tertiaryContainer = Color(0xFF4A3500),
    onTertiaryContainer = RewardPeAccentGoldContainer,
    background = RewardPeBackgroundDark,
    onBackground = RewardPeTextPrimaryDark,
    surface = RewardPeSurfaceDark,
    onSurface = RewardPeTextPrimaryDark,
    surfaceVariant = RewardPeSurfaceVariantDark,
    onSurfaceVariant = RewardPeTextSecondaryDark,
    outline = RewardPeOutlineDark,
    error = RewardPeError,
    onError = Color.White
)

val RewardPeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RewardPeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RewardPeDarkColorScheme else RewardPeLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                runCatching {
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RewardPeTypography,
        shapes = RewardPeShapes,
        content = content
    )
}
