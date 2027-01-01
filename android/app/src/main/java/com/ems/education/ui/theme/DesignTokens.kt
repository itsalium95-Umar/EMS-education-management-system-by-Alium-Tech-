package com.ems.education.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Strict 8-point spatial spacing grid enforced across every screen, card, dialog, and form.
 */
object EmsSpacing {
    val grid1 = 8.dp
    val grid2 = 16.dp
    val grid3 = 24.dp
    val grid4 = 32.dp
    val grid5 = 40.dp

    // Semantic aliases strictly mapped to 8dp multiples
    val xxs = 8.dp
    val xs = 8.dp
    val sm = 16.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
}

/**
 * Standardized 8-point corner radius tokens for layered Liquid Glass surfaces.
 */
object EmsRadius {
    val xs = 8.dp
    val sm = 16.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val pill = 100.dp
}

/**
 * Component sizing & layout clearances aligned to the 8-point grid.
 */
object EmsSize {
    val iconSm = 16.dp
    val iconMd = 20.dp
    val iconLg = 24.dp

    val avatarSm = 40.dp
    val avatarMd = 48.dp
    val avatarLg = 64.dp

    val minTouchTarget = 48.dp
    val buttonHeight = 48.dp
    val compactButtonHeight = 40.dp
    val bottomDockClearance = 128.dp
    val fabBottomOffset = 96.dp
    val fabListBottomClearance = 184.dp

    val borderThin = 1.dp
    val borderFocus = 1.5.dp
}

/**
 * Consolidated 4-Level Type Scale: Display, Title, Body, Label.
 * Every text element across the application uses one of these exact 4 scale levels.
 */
object EmsType {
    val Display = TextStyle(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    )
    val Title = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    )
    val Body = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    )
    val Label = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    )
}

/**
 * Material 3 Typography strictly consolidated to the 4-level EMS Type Scale.
 */
val EmsTypography = Typography(
    displayLarge = EmsType.Display,
    displayMedium = EmsType.Display,
    displaySmall = EmsType.Display,
    headlineLarge = EmsType.Display,
    headlineMedium = EmsType.Display,
    headlineSmall = EmsType.Title,
    titleLarge = EmsType.Title,
    titleMedium = EmsType.Title,
    titleSmall = EmsType.Title,
    bodyLarge = EmsType.Body,
    bodyMedium = EmsType.Body,
    bodySmall = EmsType.Body,
    labelLarge = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = EmsType.Label,
    labelSmall = EmsType.Label
)
