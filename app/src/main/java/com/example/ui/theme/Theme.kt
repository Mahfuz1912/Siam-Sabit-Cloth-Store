package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DokanSemanticColors(
    val profit: Color,
    val profitContainer: Color,
    val due: Color,
    val dueContainer: Color,
    val brass: Color,
    val brassContainer: Color,
    val cash: Color,
    val cashContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalDokanColors = staticCompositionLocalOf {
    DokanSemanticColors(
        profit = ProfitGreenLight,
        profitContainer = ProfitGreenBgLight,
        due = DueRedLight,
        dueContainer = DueRedBgLight,
        brass = BrassAccentLight,
        brassContainer = BrassBgLight,
        cash = CashBlueLight,
        cashContainer = CashBlueBgLight,
        heroStart = HeroTealStart,
        heroEnd = HeroTealEnd,
        cardBorder = WarmOutlineVariantLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = GoldSecondaryLight,
    onSecondary = GoldOnSecondaryLight,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = GoldOnContainerLight,
    tertiary = TerracottaTertiaryLight,
    onTertiary = TerracottaOnTertiaryLight,
    tertiaryContainer = TerracottaContainerLight,
    onTertiaryContainer = TerracottaOnContainerLight,
    background = CreamBackgroundLight,
    onBackground = InkOnSurfaceLight,
    surface = CreamSurfaceLight,
    onSurface = InkOnSurfaceLight,
    surfaceVariant = CreamSurfaceVariantLight,
    onSurfaceVariant = MutedOnSurfaceLight,
    surfaceContainerLowest = CreamCardLight,
    surfaceContainerLow = CreamCardLight,
    surfaceContainer = CreamSurfaceHighLight,
    surfaceContainerHigh = CreamSurfaceVariantLight,
    surfaceContainerHighest = CreamSurfaceVariantLight,
    outline = WarmOutlineLight,
    outlineVariant = WarmOutlineVariantLight,
    error = TerracottaTertiaryLight,
    onError = Color.White,
    errorContainer = TerracottaContainerLight,
    onErrorContainer = TerracottaOnContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = GoldSecondaryDark,
    onSecondary = GoldOnSecondaryDark,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = GoldOnContainerDark,
    tertiary = TerracottaTertiaryDark,
    onTertiary = TerracottaOnTertiaryDark,
    tertiaryContainer = TerracottaContainerDark,
    onTertiaryContainer = TerracottaOnContainerDark,
    background = SlateTealBgDark,
    onBackground = InkOnSurfaceDark,
    surface = SlateTealSurfaceDark,
    onSurface = InkOnSurfaceDark,
    surfaceVariant = SlateTealHighDark,
    onSurfaceVariant = MutedOnSurfaceDark,
    surfaceContainerLowest = SlateTealBgDark,
    surfaceContainerLow = SlateTealCardDark,
    surfaceContainer = SlateTealCardDark,
    surfaceContainerHigh = SlateTealHighDark,
    surfaceContainerHighest = SlateTealHighDark,
    outline = WarmOutlineDark,
    outlineVariant = WarmOutlineVariantDark,
    error = TerracottaTertiaryDark,
    onError = TerracottaOnTertiaryDark,
    errorContainer = TerracottaContainerDark,
    onErrorContainer = TerracottaOnContainerDark
)

val SmartDokanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SmartDokanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        DokanSemanticColors(
            profit = ProfitGreenDark,
            profitContainer = ProfitGreenBgDark,
            due = DueRedDark,
            dueContainer = DueRedBgDark,
            brass = BrassAccentDark,
            brassContainer = BrassBgDark,
            cash = CashBlueDark,
            cashContainer = CashBlueBgDark,
            heroStart = HeroTealDarkStart,
            heroEnd = HeroTealDarkEnd,
            cardBorder = WarmOutlineVariantDark,
            isDark = true
        )
    } else {
        DokanSemanticColors(
            profit = ProfitGreenLight,
            profitContainer = ProfitGreenBgLight,
            due = DueRedLight,
            dueContainer = DueRedBgLight,
            brass = BrassAccentLight,
            brassContainer = BrassBgLight,
            cash = CashBlueLight,
            cashContainer = CashBlueBgLight,
            heroStart = HeroTealStart,
            heroEnd = HeroTealEnd,
            cardBorder = WarmOutlineVariantLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalDokanColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SmartDokanTypography,
            shapes = SmartDokanShapes,
            content = content
        )
    }
}
