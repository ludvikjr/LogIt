package com.logit.app.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalLogItColors = staticCompositionLocalOf { LightLogItColors }
private val LocalLogItTypography = staticCompositionLocalOf { DefaultLogItTypography }

/** Tint of a pressed element: `text/primary` at 10 % darkens light surfaces and accent fills alike. */
private const val PRESSED_TINT_ALPHA = 0.10f

/** The single Compose theme built from the Figma tokens (constitution V). */
@Composable
fun LogItTheme(content: @Composable () -> Unit) {
    val colors = LightLogItColors
    CompositionLocalProvider(
        LocalLogItColors provides colors,
        LocalLogItTypography provides DefaultLogItTypography,
        LocalIndication provides PressIndication(colors.textPrimary.copy(alpha = PRESSED_TINT_ALPHA)),
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.accentPrimary,
            backgroundColor = colors.accentPrimarySoft,
        ),
        content = content,
    )
}

object LogItTheme {
    val colors: LogItColors
        @Composable @ReadOnlyComposable get() = LocalLogItColors.current

    val typography: LogItTypography
        @Composable @ReadOnlyComposable get() = LocalLogItTypography.current
}
