package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme

/**
 * Hero card of client mode without a scheduled block (Figma 330:13151, UC09 4a): "Your own plan",
 * "No block scheduled" and the hint to create a block in coach mode. The glow is the 220 dp circle
 * of the frame, centered 61 dp from the right edge and 20 dp from the top.
 */
@Composable
fun OwnPlanCard(modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind {
                drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 20.dp.toPx()), 170.dp.toPx())
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LogItText("Your own plan".uppercase(), LogItTheme.typography.overline, colors.accentSecondary)
        LogItText("No block scheduled", LogItTheme.typography.title1, colors.textOnHero)
        LogItText(
            "Switch to Coaching to create a block for yourself.",
            LogItTheme.typography.caption,
            colors.textOnHeroMuted,
            Modifier.fillMaxWidth(),
        )
    }
}
