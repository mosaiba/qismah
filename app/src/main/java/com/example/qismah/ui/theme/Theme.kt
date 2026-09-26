package com.example.qismah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider

private val LightColorScheme = lightColorScheme(
    primary = QismaPrimaryLight,
    onPrimary = QismaOnPrimaryLight,
    primaryContainer = QismaPrimaryContainerLight,
    onPrimaryContainer = QismaOnPrimaryContainerLight,
    secondary = QismaSecondaryLight,
    tertiary = QismaTertiaryLight,
    surface = QismaSurfaceLight,
    surfaceContainerLow = QismaSurfaceContainerLowLight,
    surfaceContainer = QismaSurfaceContainerLight,
    surfaceContainerHigh = QismaSurfaceContainerHighLight,
    tertiaryContainer = CreditContainerLight,
    onTertiaryContainer = OnCreditContainerLight,
    errorContainer = DebtContainerLight,
    onErrorContainer = OnDebtContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = QismaPrimaryDark,
    onPrimary = QismaOnPrimaryDark,
    primaryContainer = QismaPrimaryContainerDark,
    onPrimaryContainer = QismaOnPrimaryContainerDark,
    secondary = QismaSecondaryDark,
    tertiary = QismaTertiaryDark,
    surface = QismaSurfaceDark,
    surfaceContainerLow = QismaSurfaceContainerLowDark,
    surfaceContainer = QismaSurfaceContainerDark,
    surfaceContainerHigh = QismaSurfaceContainerHighDark,
    tertiaryContainer = CreditContainerDark,
    onTertiaryContainer = OnCreditContainerDark,
    errorContainer = DebtContainerDark,
    onErrorContainer = OnDebtContainerDark
)

private val QismaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * ثيم قِسمة: Material3 بهوية العلامة (dynamicColor معطّل افتراضياً للحفاظ عليها).
 */
@Composable
fun QismahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = QismaShapes,
        content = content
    )
}

/**
 * جذر التطبيق: يفرض اتجاه RTL (التطبيق عربي بالكامل) + الثيم + Surface.
 * Compose يدعم RTL تلقائياً عبر Arrangement/Alignment.Start/End —
 * المهم تجنب Left/Right الصريحة في كل الشاشات.
 */
@Composable
fun QismaAppRoot(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        QismahTheme(darkTheme = darkTheme) {
            content()
        }
    }
}
