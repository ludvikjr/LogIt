package com.logit.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Color tokens from Figma (file R2OHWABmO6U76IdqiberzM, Foundations / Semantic palette 173:11771).
 * Names follow the Figma variables: `accent/primary` → [accentPrimary] and so on.
 *
 * Semantics (constitution V): primary = progress, done, main action; secondary = now, new;
 * tertiary = less important metadata; warning = needs attention soon; danger = destructive, overdue.
 */
@Immutable
data class LogItColors(
    val accentPrimary: Color,
    val accentPrimarySoft: Color,
    val accentSecondary: Color,
    val accentSecondarySoft: Color,
    val accentTertiary: Color,
    val accentTertiarySoft: Color,
    val statusWarning: Color,
    val statusWarningSoft: Color,
    val statusDanger: Color,
    val statusDangerSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textOnAccent: Color,
    val textOnSecondary: Color,
    val textOnHero: Color,
    val textOnHeroMuted: Color,
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgInset: Color,
    val bgHero: Color,
    val borderSubtle: Color,
)

val LightLogItColors = LogItColors(
    accentPrimary = Color(0xFF5B4CF5),
    accentPrimarySoft = Color(0xFFECEAFF),
    accentSecondary = Color(0xFFFF6B35),
    accentSecondarySoft = Color(0xFFFFEBE1),
    accentTertiary = Color(0xFF5E5B66),
    accentTertiarySoft = Color(0xFFEEEBE5),
    statusWarning = Color(0xFFC27C00),
    statusWarningSoft = Color(0xFFFFF0CC),
    statusDanger = Color(0xFFE5484D),
    statusDangerSoft = Color(0xFFFFE8E8),
    textPrimary = Color(0xFF15161C),
    textSecondary = Color(0xFF6B6A72),
    textTertiary = Color(0xFFA3A1A8),
    textOnAccent = Color(0xFFFFFFFF),
    textOnSecondary = Color(0xFFFFFFFF),
    textOnHero = Color(0xFFFFFFFF),
    textOnHeroMuted = Color(0xFFA9A6C7),
    bgCanvas = Color(0xFFF5F3EF),
    bgSurface = Color(0xFFFFFFFF),
    bgInset = Color(0xFFF0EDE7),
    bgHero = Color(0xFF17152B),
    borderSubtle = Color(0xFFE9E5DE),
)
