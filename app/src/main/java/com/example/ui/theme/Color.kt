package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ==================== DARK MODE PALETTE (SPEC) ====================
val DarkBackground = Color(0xFF0B0F14)
val DarkSurface = Color(0xFF10161D)
val DarkCard = Color(0xFF151C24)
val DarkElevated = Color(0xFF1E2733)
val DarkBorder = Color(0xFF2B3746)

val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFFAAB4C0)

val NeonLime = Color(0xFFB8F500)
val NeonLimeContainer = Color(0xFF233207)

// ==================== DAYLIGHT / LIGHT MODE PALETTE (WCAG AA) ====================
val LightBackground = Color(0xFFF4F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFFFFFFF)
val LightCardVariant = Color(0xFFE9EFF6)
val LightBorder = Color(0xFFCBD5E1)

val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF334155)

// High-contrast accessible lime-green primary for light surfaces (white text contrast > 5.0:1)
val LightActiveLime = Color(0xFF4D7C0F)
val LightActiveLimeContainer = Color(0xFFE6F4C7)

// ==================== SEMANTIC STATUS COLORS ====================
val CompletedGreen = Color(0xFF22C55E)
val CompletedGreenDark = Color(0xFF15803D)
val CompletedGreenContainerDark = Color(0xFF0E311D)
val CompletedGreenContainerLight = Color(0xFFDCFCE7)

val WarningAmber = Color(0xFFF59E0B)
val WarningAmberDark = Color(0xFFB45309)
val WarningContainerDark = Color(0xFF332307)
val WarningContainerLight = Color(0xFFFEF3C7)

val ErrorRed = Color(0xFFEF4444)
val ErrorRedDark = Color(0xFFDC2626)
val ErrorContainerDark = Color(0xFF381316)
val ErrorContainerLight = Color(0xFFFEE2E2)

// Legacy / Shared Accent Aliases
val PitchBlack = DarkBackground
val CyanRecovery = Color(0xFF2CE6C8)
val CyanRecoveryDark = Color(0xFF0F766E)
val CyanContainerDark = Color(0xFF0B2F2A)
val CyanContainerLight = Color(0xFFCCFBF1)
val AmberAccent = WarningAmber
