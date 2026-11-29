package com.zeni.app.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Zeni's editorial identity: warm cream paper, deep forest ink, lime energy and
 * lavender contrast. Money roles keep their own accessible colours so income,
 * expenses and warnings remain distinguishable in every appearance mode.
 */
val LimeGreen = Color(0xFFD4F45A)
val Lavender = Color(0xFFC8B2F2)
val WarmCream = Color(0xFFF3EFE5)
val DeepForest = Color(0xFF142B20)
val SoftWhite = Color(0xFFFBF9F2)
// Warm grey reaches AA on cream without dulling the brand colours.
val MutedGrey = Color(0xFF6E7168)
val LightBorder = Color(0xFFD8D0C1)

val DarkBackground = Color(0xFF101A14)
val DarkSurface = Color(0xFF1A2A20)
val DarkElevated = Color(0xFF243528)
val DarkText = Color(0xFFF3EFE5)
val DarkSecondaryText = Color(0xFFC3CABC)
val DarkOutline = Color(0xFF3D5141)

val IncomeLight = Color(0xFF3E6B3A)
val IncomeDark = LimeGreen
val ExpenseLight = Color(0xFFA34A3B)
val ExpenseDark = Color(0xFFEBA994)
val ExpenseContainerLight = Color(0xFFF3DED7)
val ExpenseContainerDark = Color(0xFF482B25)

val WarningLight = Color(0xFF8A5A00)
val WarningDark = Color(0xFFE8C07D)

/** Ink for solid lime and lavender surfaces. */
val OnLime = DeepForest
val OnLavender = DeepForest
/** Ink for solid forest surfaces. */
val OnForest = WarmCream

/** Muted, distinct colours for the four bottom destinations. */
data class NavigationPalette(
    val icon: Color,
    val container: Color,
)

private val NavHomeLight = NavigationPalette(DeepForest, Color(0xFFE4F3B8))
private val NavHomeDark = NavigationPalette(LimeGreen, Color(0xFF26382A))
private val NavHistoryLight = NavigationPalette(Color(0xFF5D7A94), Color(0xFFE4EDF4))
private val NavHistoryDark = NavigationPalette(Color(0xFFB5CCE1), Color(0xFF293540))
private val NavBudgetLight = NavigationPalette(Color(0xFF9C741F), Color(0xFFF5EBD6))
private val NavBudgetDark = NavigationPalette(Color(0xFFE8C07D), Color(0xFF3B3422))
private val NavReportsLight = NavigationPalette(Color(0xFF7D69A5), Color(0xFFE9E1F6))
private val NavReportsDark = NavigationPalette(Lavender, Color(0xFF322D42))

@Composable
private fun ColorScheme.isLightBackground(): Boolean = background.luminance() > 0.5f

val ColorScheme.navHomePalette: NavigationPalette
    @Composable get() = if (isLightBackground()) NavHomeLight else NavHomeDark

val ColorScheme.navHistoryPalette: NavigationPalette
    @Composable get() = if (isLightBackground()) NavHistoryLight else NavHistoryDark

val ColorScheme.navBudgetPalette: NavigationPalette
    @Composable get() = if (isLightBackground()) NavBudgetLight else NavBudgetDark

val ColorScheme.navReportsPalette: NavigationPalette
    @Composable get() = if (isLightBackground()) NavReportsLight else NavReportsDark

val ColorScheme.income: Color
    @Composable get() = if (isLightBackground()) IncomeLight else IncomeDark

val ColorScheme.expense: Color
    @Composable get() = if (isLightBackground()) ExpenseLight else ExpenseDark

val ColorScheme.expenseContainer: Color
    @Composable get() = if (isLightBackground()) ExpenseContainerLight else ExpenseContainerDark

val ColorScheme.warning: Color
    @Composable get() = if (isLightBackground()) WarningLight else WarningDark

/** Forest on cream, lime on forest: the brand ink for selected/positive states. */
val ColorScheme.primaryInk: Color
    @Composable get() = if (isLightBackground()) DeepForest else LimeGreen

/** Forest ink on cream in Day; lime on forest in Night. */
val ColorScheme.primaryActionContainer: Color
    @Composable get() = if (isLightBackground()) DeepForest else LimeGreen

val ColorScheme.onPrimaryAction: Color
    @Composable get() = if (isLightBackground()) WarmCream else DeepForest

val LightColorScheme = lightColorScheme(
    primary = LimeGreen,
    onPrimary = OnLime,
    primaryContainer = Lavender,
    onPrimaryContainer = OnLavender,
    secondary = MutedGrey,
    onSecondary = SoftWhite,
    secondaryContainer = Color(0xFFEDE8DC),
    onSecondaryContainer = DeepForest,
    tertiary = Lavender,
    onTertiary = OnLavender,
    tertiaryContainer = Color(0xFFE7DDF8),
    onTertiaryContainer = DeepForest,
    background = WarmCream,
    onBackground = DeepForest,
    surface = SoftWhite,
    onSurface = DeepForest,
    surfaceVariant = Color(0xFFEDE8DC),
    onSurfaceVariant = MutedGrey,
    surfaceDim = Color(0xFFE4DED0),
    surfaceBright = SoftWhite,
    surfaceContainerLowest = SoftWhite,
    surfaceContainerLow = Color(0xFFF9F6EE),
    surfaceContainer = Color(0xFFF5F1E8),
    surfaceContainerHigh = Color(0xFFEEE9DE),
    surfaceContainerHighest = SoftWhite,
    surfaceTint = LimeGreen,
    outline = Color(0xFF7E8378),
    outlineVariant = LightBorder,
    error = ExpenseLight,
    onError = SoftWhite,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = Color(0xFF5C1C13),
    inverseSurface = DeepForest,
    inverseOnSurface = DarkText,
    inversePrimary = LimeGreen,
    scrim = Color(0xFF0C120D),
)

val DarkColorScheme = darkColorScheme(
    primary = LimeGreen,
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF3E5232),
    onPrimaryContainer = DarkText,
    secondary = DarkSecondaryText,
    onSecondary = DarkBackground,
    secondaryContainer = DarkElevated,
    onSecondaryContainer = DarkText,
    tertiary = Lavender,
    onTertiary = DarkBackground,
    tertiaryContainer = Color(0xFF3B3150),
    onTertiaryContainer = DarkText,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = DarkSecondaryText,
    surfaceDim = DarkBackground,
    surfaceBright = Color(0xFF2C3E30),
    surfaceContainerLowest = Color(0xFF0C150F),
    surfaceContainerLow = Color(0xFF152318),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF223428),
    surfaceContainerHighest = DarkElevated,
    surfaceTint = LimeGreen,
    outline = Color(0xFF849184),
    outlineVariant = DarkOutline,
    error = ExpenseDark,
    onError = DarkBackground,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = Color(0xFFF7DAD2),
    inverseSurface = WarmCream,
    inverseOnSurface = DeepForest,
    inversePrimary = LimeGreen,
    scrim = Color(0xFF000000),
)
