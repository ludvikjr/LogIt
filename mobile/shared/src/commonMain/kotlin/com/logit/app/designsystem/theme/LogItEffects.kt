package com.logit.app.designsystem.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Effect styles from Figma (`Redesign/Card`, `Redesign/Float`, `Redesign/Glow`). */
object LogItEffects {
    private val shadowTint = Color(0xFF17142B)

    /** `Redesign/Card`: 0/1 blur 2 @4 % + 0/6 blur 18 @6 %. */
    fun Modifier.cardShadow(shape: Shape): Modifier = this
        .dropShadow(shape, Shadow(radius = 18.dp, color = shadowTint.copy(alpha = 0.06f), offset = DpOffset(0.dp, 6.dp)))
        .dropShadow(shape, Shadow(radius = 2.dp, color = shadowTint.copy(alpha = 0.04f), offset = DpOffset(0.dp, 1.dp)))

    /** `Redesign/Float`: 0/2 blur 6 @6 % + 0/14 blur 34 @14 %. */
    fun Modifier.floatShadow(shape: Shape): Modifier = this
        .dropShadow(shape, Shadow(radius = 34.dp, color = shadowTint.copy(alpha = 0.14f), offset = DpOffset(0.dp, 14.dp)))
        .dropShadow(shape, Shadow(radius = 6.dp, color = shadowTint.copy(alpha = 0.06f), offset = DpOffset(0.dp, 2.dp)))

    /** `Redesign/Glow`: accent glow under the primary button, 0/8 blur 20 spread −4 @35 %. */
    fun Modifier.glowShadow(shape: Shape): Modifier = this
        .dropShadow(
            shape,
            Shadow(radius = 20.dp, color = Color(0xFF5C4DF5).copy(alpha = 0.35f), spread = (-4).dp, offset = DpOffset(0.dp, 8.dp)),
        )
}
