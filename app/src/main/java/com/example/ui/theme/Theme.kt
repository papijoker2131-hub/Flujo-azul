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

data class FinanceExtendedColors(
    val income: Color,
    val onIncome: Color,
    val incomeContainer: Color,
    val expense: Color,
    val onExpense: Color,
    val expenseContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val cardElevated: Color,
    val subtleDivider: Color,
)

val LocalFinanceColors = staticCompositionLocalOf {
    FinanceExtendedColors(
        income = IncomeEmerald,
        onIncome = PureWhite,
        incomeContainer = IncomeContainerLight,
        expense = ExpenseCoral,
        onExpense = PureWhite,
        expenseContainer = ExpenseContainerLight,
        pending = AmberPending,
        pendingContainer = AmberContainerLight,
        cardElevated = PureWhite,
        subtleDivider = SlateBorder,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SapphirePrimary,
    onPrimary = PureWhite,
    primaryContainer = AzureLight,
    onPrimaryContainer = SapphireDeep,
    secondary = AzureAccent,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE5F1FF),
    onSecondaryContainer = SapphireMidnight,
    tertiary = IncomeEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = IncomeContainerLight,
    onTertiaryContainer = IncomeEmeraldDeep,
    background = IceCanvas,
    onBackground = SapphireMidnight,
    surface = PureWhite,
    onSurface = SapphireMidnight,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    outlineVariant = Color(0xFFE3ECF8),
    error = ExpenseCoral,
    onError = PureWhite,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCoralDeep,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFF7CB2FF),
    onSecondary = Color(0xFF042156),
    secondaryContainer = Color(0xFF153466),
    onSecondaryContainer = Color(0xFFDCEAFF),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003828),
    tertiaryContainer = DarkIncomeContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1B3357),
    error = Color(0xFFFF7A7E),
    onError = Color(0xFF4C0D10),
    errorContainer = DarkExpenseContainer,
    onErrorContainer = Color(0xFFFFD0D2),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FlujoAzulTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Intentionally enforce brand sapphire palette over wallpaper dynamic colors for visual identity
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) {
        FinanceExtendedColors(
            income = Color(0xFF34D399),
            onIncome = Color(0xFF003828),
            incomeContainer = DarkIncomeContainer,
            expense = Color(0xFFFF7A7E),
            onExpense = Color(0xFF4C0D10),
            expenseContainer = DarkExpenseContainer,
            pending = Color(0xFFFBBF24),
            pendingContainer = DarkAmberContainer,
            cardElevated = DarkSurface,
            subtleDivider = DarkOutline,
        )
    } else {
        FinanceExtendedColors(
            income = IncomeEmerald,
            onIncome = PureWhite,
            incomeContainer = IncomeContainerLight,
            expense = ExpenseCoral,
            onExpense = PureWhite,
            expenseContainer = ExpenseContainerLight,
            pending = AmberPending,
            pendingContainer = AmberContainerLight,
            cardElevated = PureWhite,
            subtleDivider = SlateBorder,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
