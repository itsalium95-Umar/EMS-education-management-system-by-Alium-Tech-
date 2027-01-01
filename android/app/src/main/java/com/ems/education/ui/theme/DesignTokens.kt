package com.ems.education.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Consistent adaptive spacing grid enforced across every screen, card, dialog, and form.
 * - Screen Horizontal Padding: 20dp (EmsSpacing.screen)
 * - Section Spacing: 24dp (EmsSpacing.lg)
 * - Card Padding: 16dp (EmsSpacing.md)
 * - Card Gap: 12dp (EmsSpacing.sm)
 * - Icon/Text Gap: 8dp (EmsSpacing.xs)
 * - Form Field Gap: 16dp (EmsSpacing.md)
 */
object EmsSpacing {
    val grid1 = 8.dp
    val grid2 = 16.dp
    val grid3 = 24.dp
    val grid4 = 32.dp
    val grid5 = 40.dp

    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val screen = 20.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
}

/**
 * Unified corner radius system across all cards, inputs, chips, and modals.
 */
object EmsRadius {
    val xs = 10.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val pill = 100.dp
}

/**
 * Component sizing & layout clearances aligned across screens and bottom navigation.
 */
object EmsSize {
    val iconSm = 16.dp
    val iconMd = 20.dp
    val iconLg = 24.dp

    val avatarSm = 40.dp
    val avatarMd = 48.dp
    val avatarLg = 56.dp

    val minTouchTarget = 48.dp
    val buttonHeight = 48.dp
    val compactButtonHeight = 40.dp
    val chipHeight = 36.dp
    val fieldHeight = 52.dp
    val bottomDockClearance = 136.dp
    val fabBottomOffset = 98.dp
    val fabListBottomClearance = 196.dp

    val borderThin = 1.dp
    val borderFocus = 1.5.dp
}

/**
 * Balanced Typography Hierarchy:
 * - Display / Hero KPI: 24sp Bold
 * - PageHeading: 22sp Bold
 * - SectionHeading: 18sp SemiBold
 * - Title / Dialog Title: 16sp SemiBold
 * - CardHeading: 15sp SemiBold
 * - Body: 14sp Normal
 * - Secondary: 13sp Normal
 * - Label / Caption: 12sp Medium / 11sp Medium
 */
object EmsType {
    val Display = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    )
    val PageHeading = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    )
    val SectionHeading = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    )
    val Title = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    )
    val CardHeading = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    )
    val Body = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    )
    val Secondary = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    )
    val Label = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    )
    val Caption = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp
    )
}

/**
 * Material 3 Typography aligned to the unified EMS Type Scale.
 */
val EmsTypography = Typography(
    displayLarge = EmsType.Display,
    displayMedium = EmsType.Display,
    displaySmall = EmsType.PageHeading,
    headlineLarge = EmsType.PageHeading,
    headlineMedium = EmsType.SectionHeading,
    headlineSmall = EmsType.SectionHeading,
    titleLarge = EmsType.SectionHeading,
    titleMedium = EmsType.Title,
    titleSmall = EmsType.CardHeading,
    bodyLarge = EmsType.Body,
    bodyMedium = EmsType.Body,
    bodySmall = EmsType.Secondary,
    labelLarge = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = EmsType.Label,
    labelSmall = EmsType.Caption
)
