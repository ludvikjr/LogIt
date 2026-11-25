package com.logit.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Text styles `Redesign/...` from Figma. Sizes, line heights, letter spacing and weights follow
 * Figma exactly. TODO(FONT) (constitution V): Figma uses SF Pro (including the Expanded width
 * for display styles); until the font is decided, the platform system font is used.
 */
@Immutable
data class LogItTypography(
    val displayL: TextStyle,
    val displayNumber: TextStyle,
    /** `Redesign/Number M`: SF Pro Expanded Bold 22/26 (invite hero title). */
    val numberM: TextStyle,
    val title1: TextStyle,
    val title2: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val caption: TextStyle,
    val captionStrong: TextStyle,
    val micro: TextStyle,
    val overline: TextStyle,
    /** Wordmark in the login hero ("LogIt", SF Pro Expanded Heavy 26/28). */
    val brand: TextStyle,
)

private val base = TextStyle(fontFamily = FontFamily.Default)

val DefaultLogItTypography = LogItTypography(
    displayL = base.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight(760), letterSpacing = (-0.5).sp),
    displayNumber = base.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight(760), letterSpacing = (-0.5).sp),
    numberM = base.copy(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight(760), letterSpacing = (-0.3).sp),
    title1 = base.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    title2 = base.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight(590), letterSpacing = (-0.2).sp),
    body = base.copy(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    bodyStrong = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(590)),
    caption = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    captionStrong = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight(590)),
    micro = base.copy(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight(510)),
    overline = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight(650), letterSpacing = 0.6.sp),
    brand = base.copy(fontSize = 26.sp, lineHeight = 28.sp, fontWeight = FontWeight(870), letterSpacing = (-0.26).sp),
)
