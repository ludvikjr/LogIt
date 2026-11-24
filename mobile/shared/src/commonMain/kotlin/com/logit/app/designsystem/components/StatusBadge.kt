package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import org.jetbrains.compose.resources.DrawableResource

/** A small decorative icon placed on the badge at Figma coordinates (sparkles, zap). */
data class BadgeDecoration(val icon: DrawableResource, val size: Dp, val x: Dp, val y: Dp, val tint: Color)

enum class BadgeTone { Primary, Secondary }

/**
 * 140 dp soft circle with a 96 dp colored circle and a 44 dp white icon (Figma "Badge" on the
 * Account created, Reset link sent and Reset link expired screens).
 */
@Composable
fun StatusBadge(
    icon: DrawableResource,
    tone: BadgeTone,
    decorations: List<BadgeDecoration> = emptyList(),
) {
    val colors = LogItTheme.colors
    val (soft, strong) = when (tone) {
        BadgeTone.Primary -> colors.accentPrimarySoft to colors.accentPrimary
        BadgeTone.Secondary -> colors.accentSecondarySoft to colors.accentSecondary
    }
    // Decorations may overflow the soft circle (as in Figma), so the outer box is not clipped.
    Box(Modifier.size(140.dp).background(soft, CircleShape)) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(96.dp)
                .floatShadow(CircleShape)
                .clip(CircleShape)
                .background(strong),
            contentAlignment = Alignment.Center,
        ) {
            LogItIcon(icon, colors.textOnAccent, Modifier.size(44.dp))
        }
        decorations.forEach { d ->
            LogItIcon(d.icon, d.tint, Modifier.offset(d.x, d.y).size(d.size))
        }
    }
}
