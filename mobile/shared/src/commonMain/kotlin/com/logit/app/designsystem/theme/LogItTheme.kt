package com.logit.app.designsystem.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalLogItColors = staticCompositionLocalOf { LightLogItColors }
private val LocalLogItTypography = staticCompositionLocalOf { DefaultLogItTypography }

/** The single Compose theme built from the Figma tokens (constitution V). */
@Composable
fun LogItTheme(content: @Composable () -> Unit) {
    val colors = LightLogItColors
    CompositionLocalProvider(
        LocalLogItColors provides colors,
        LocalLogItTypography provides DefaultLogItTypography,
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
