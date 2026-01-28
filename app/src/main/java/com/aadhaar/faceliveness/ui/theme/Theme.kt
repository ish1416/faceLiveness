package com.aadhaar.faceliveness.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LivenessColors {
    val Primary = Color(0xFFFFD000) // YellowSense Yellow
    val Accent = Color(0xFFFFA000)
    val Background = Color(0xFFFFFFFF)
    val Surface = Color(0xFFF6F8FC)
    val SurfaceVariant = Color(0xFFF0F2F8)
    val OnBackground = Color(0xFF1A1A1A)
    val OnSurface = Color(0xFF2D2D2D)
    val OnSurfaceVariant = Color(0xFF6B7280)
    val OnPrimary = Color(0xFF000000)
    val GradientStart = Color(0xFFFFD000)
    val GradientMiddle = Color(0xFFFFA000)
    val GradientEnd = Color(0xFFFFFFFF)
    val SuccessGradientStart = Color(0xFF2ECC71)
    val SuccessGradientEnd = Color(0xFF27AE60)
    val ErrorGradientStart = Color(0xFFFF6B6B)
    val ErrorGradientEnd = Color(0xFFE74C3C)
    val Success = Color(0xFF2ECC71)
    val Error = Color(0xFFFF6B6B)
}

object LivenessTypography {
    val displayLarge = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold
    )
    val displayMedium = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold
    )
    val headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold
    )
    val titleMedium = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium
    )
    val bodyLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal
    )
    val bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal
    )
    val labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
}