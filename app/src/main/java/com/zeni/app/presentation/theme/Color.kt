package com.zeni.app.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val ZeniGreen = Color(0xFF2E7D5B)
// Lifted from #80C49C so onPrimary/onSecondary reaches WCAG AA (5.1:1 on #005430).
val ZeniGreenLight = Color(0xFF8FCFAA)
val ZeniGreenDark = Color(0xFF005430)
val ZeniSurfaceTint = Color(0xFFD9EADF)

/**
 * Money-out and warning states get their own roles. Error red stays reserved for actual
 * errors, so a normal expense or a near-limit budget is never mistaken for a failure.
 */
val ExpenseLight = Color(0xFFB14A2B)
val ExpenseDark = Color(0xFFFFB59B)
val WarningLight = Color(0xFF8D5B00)
val WarningDark = Color(0xFFFFCC80)

val ColorScheme.expense: Color
    @Composable get() = if (background.luminance() > 0.5f) ExpenseLight else ExpenseDark

val ColorScheme.warning: Color
    @Composable get() = if (background.luminance() > 0.5f) WarningLight else WarningDark

val LightColorScheme = lightColorScheme(
    primary = ZeniGreen,
    onPrimary = Color.White,
    primaryContainer = ZeniSurfaceTint,
    onPrimaryContainer = ZeniGreenDark,
    secondary = ZeniGreenLight,
    onSecondary = ZeniGreenDark,
)

val DarkColorScheme = darkColorScheme(
    primary = ZeniGreenLight,
    onPrimary = ZeniGreenDark,
    primaryContainer = ZeniGreenDark,
    onPrimaryContainer = ZeniSurfaceTint,
    secondary = ZeniGreen,
    onSecondary = Color.White,
)
