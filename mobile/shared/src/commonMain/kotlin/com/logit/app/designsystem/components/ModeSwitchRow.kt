package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_dumbbell_22
import com.logit.app.resources.ic_swap_17

/**
 * Row of the profile "Mode" section (Figma 202:12576): dumbbell tile, title, subtitle and the round
 * swap button. The whole row is one button; inside a [LogItCard] it gives the 14 dp card padding
 * of the frame.
 */
@Composable
fun ModeSwitchRow(title: String, subtitle: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Res.drawable.ic_dumbbell_22, colors.accentSecondary, colors.accentSecondarySoft, 44.dp, 22.dp, 14.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(subtitle, LogItTheme.typography.caption, colors.textSecondary)
        }
        Box(Modifier.size(36.dp).clip(CircleShape).background(colors.accentSecondary), contentAlignment = Alignment.Center) {
            LogItIcon(Res.drawable.ic_swap_17, colors.textOnSecondary, Modifier.size(17.dp))
        }
    }
}
