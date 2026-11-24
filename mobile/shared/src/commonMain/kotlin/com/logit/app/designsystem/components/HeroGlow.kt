package com.logit.app.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Glow of the dark hero cards (Figma "Glow": a blurred circle at 55 % opacity, Gaussian blur 35).
 * Drawn as a radial gradient with the same geometry so it renders identically on every platform;
 * [radius] is the circle radius plus the blur extent.
 */
fun DrawScope.drawHeroGlow(color: Color, center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = 0.55f),
            0.22f to color.copy(alpha = 0.54f),
            0.61f to color.copy(alpha = 0.27f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
