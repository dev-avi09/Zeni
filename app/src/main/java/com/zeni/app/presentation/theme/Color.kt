package com.zeni.app.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Zeni's palette comes from the logo: a muted sage wordmark on warm cream.
 * Brand sage is used for actions and navigation; money roles get their own
 * accessible colours so income, expenses and warnings stay distinguishable.
 */
val SageGreen = Color(0xFF668B55)
val LightSage = Color(0xFFA8C49A)
val WarmCream = Color(0xFFFAF7EF)
val SoftWhite = Color(0xFFFFFDF8)
val DeepOlive = Color(0xFF354B30)
// #77796F from the brief is only 4.1:1 on cream; this warm grey reaches 4.6:1.
val MutedGrey = Color(0xFF6E7168)
val LightBorder = Color(0xFFE8E4D9)

val DarkBackground = Color(0xFF171B16)
val DarkSurface = Color(0xFF22291F)
val DarkElevated = Color(0xFF2B3327)
val DarkText = Color(0xFFF3F1E8)
val DarkSecondaryText = Color(0xFFB6B9AC)
val DarkOutline = Color(0xFF46503F)

// Income and the brand-coloured text roles are darkened just enough for AA on cream.
val IncomeLight = Color(0xFF4F7042)
val IncomeDark = Color(0xFFA8C49A)
val SageInkLight = Color(0xFF4E6B40)

val ExpenseLight = Color(0xFFA95342)
val ExpenseDark = Color(0xFFE8AA95)
val ExpenseContainerLight = Color(0xFFF4DED6)
val ExpenseContainerDark = Color(0xFF4A2E26)

val WarningLight = Color(0xFF8D5B00)
val WarningDark = Color(0xFFE8C07D)

/** Dark lettering on the brand sage button reaches 4.7:1; white does not. */
val OnSage = Color(0xFF111511)

/** Muted, distinct colours for the four bottom destinations. */
data class NavigationPalette(
    val icon: Color,
    val container: Color,
)

private val NavHomeLight = NavigationPalette(Color(0xFF557947), Color(0xFFE7EFE1))
private val NavHomeDark = NavigationPalette(Color(0xFFAFCBA1), Color(0xFF2C3829))
private val NavHistoryLight = NavigationPalette(Color(0xFF5D7A94), Color(0xFFE5EDF4))
private val NavHistoryDark = NavigationPalette(Color(0xFFB5CCE1), Color(0xFF293540))
private val NavBudgetLight = NavigationPalette(Color(0xFF9C741F), Color(0xFFF5EBD6))
private val NavBudgetDark = NavigationPalette(Color(0xFFE8C07D), Color(0xFF3B3422))
private val NavReportsLight = NavigationPalette(Color(0xFF7D69A5), Color(0xFFEFEAF7))
private val NavReportsDark = NavigationPalette(Color(0xFFC9BCE6), Color(0xFF322D42))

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

/** Accessible sage for selected navigation and positive financial values. */
val ColorScheme.primaryInk: Color
    @Composable get() = if (isLightBackground()) SageInkLight else LightSage

val LightColorScheme = lightColorScheme(
    primary = SageGreen,
    onPrimary = OnSage,
    primaryContainer = LightSage,
    onPrimaryContainer = DeepOlive,
    secondary = MutedGrey,
    onSecondary = SoftWhite,
    secondaryContainer = LightBorder,
    onSecondaryContainer = DeepOlive,
    tertiary = WarningLight,
    onTertiary = SoftWhite,
    tertiaryContainer = Color(0xFFF1E2C6),
    onTertiaryContainer = Color(0xFF4A3208),
    background = WarmCream,
    onBackground = DeepOlive,
    surface = SoftWhite,
    onSurface = DeepOlive,
    surfaceVariant = Color(0xFFF2EFE5),
    onSurfaceVariant = MutedGrey,
    // Material's default container roles are lavender-tinted; keep every layer warm.
    surfaceDim = Color(0xFFE6E2D7),
    surfaceBright = SoftWhite,
    surfaceContainerLowest = SoftWhite,
    surfaceContainerLow = Color(0xFFFCF9F2),
    surfaceContainer = Color(0xFFF7F3EA),
    surfaceContainerHigh = Color(0xFFF2EFE5),
    // Cards use the highest container role; pin it to soft white as specified.
    surfaceContainerHighest = SoftWhite,
    surfaceTint = SageGreen,
    outline = Color(0xFF8B8D82),
    outlineVariant = LightBorder,
    error = Color(0xFFA33B2E),
    onError = SoftWhite,
    errorContainer = Color(0xFFF7D9D2),
    onErrorContainer = Color(0xFF5C1C13),
    inverseSurface = DeepOlive,
    inverseOnSurface = DarkText,
    inversePrimary = LightSage,
    scrim = DarkBackground,
)

val DarkColorScheme = darkColorScheme(
    primary = LightSage,
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF354B30),
    onPrimaryContainer = DarkText,
    secondary = DarkSecondaryText,
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF3B4238),
    onSecondaryContainer = DarkText,
    tertiary = WarningDark,
    onTertiary = DarkBackground,
    tertiaryContainer = Color(0xFF4A3C24),
    onTertiaryContainer = Color(0xFFF7E8C8),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = DarkSecondaryText,
    surfaceDim = DarkBackground,
    surfaceBright = Color(0xFF353D30),
    surfaceContainerLowest = Color(0xFF12160F),
    surfaceContainerLow = Color(0xFF1A2017),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF30382B),
    surfaceContainerHighest = DarkElevated,
    surfaceTint = LightSage,
    outline = Color(0xFF7A8472),
    outlineVariant = DarkOutline,
    error = Color(0xFFF2B4A8),
    onError = Color(0xFF40130E),
    errorContainer = Color(0xFF5A241B),
    onErrorContainer = Color(0xFFF7DAD2),
    inverseSurface = Color(0xFFE3EBDC),
    inverseOnSurface = DarkSurface,
    inversePrimary = SageGreen,
    scrim = Color(0xFF000000),
)
