package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_swap_14

/**
 * Training mode bar at the top of client mode (Figma 330:13135, 003 FR-005): the coach's avatar,
 * "Training mode" / "You're your own coach" and the "Coaching" pill that returns to coach mode.
 */
@Composable
fun TrainingModeBar(initials: String, onCoaching: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.bgHero)
            .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(initials, colors.accentPrimary, colors.textOnAccent, size = 32.dp, textStyle = LogItTheme.typography.captionStrong)
        Column(Modifier.weight(1f)) {
            LogItText("Training mode", LogItTheme.typography.captionStrong, colors.textOnHero)
            LogItText("You're your own coach", LogItTheme.typography.micro, colors.textOnHeroMuted)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accentSecondary)
                .clickable(role = Role.Button, onClick = onCoaching)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogItIcon(Res.drawable.ic_swap_14, colors.textOnSecondary, Modifier.size(14.dp))
            LogItText("Coaching", LogItTheme.typography.captionStrong, colors.textOnSecondary)
        }
    }
}
