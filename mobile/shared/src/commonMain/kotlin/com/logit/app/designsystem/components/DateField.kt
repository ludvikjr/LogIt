package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.logit.app.resources.ic_calendar_20

/** A date field in a card (Figma 407:15872 "From" / "To"): caption label, the date and the calendar icon on `bg/inset`. */
@Composable
fun DateField(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.clip(shape).background(colors.bgInset).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(label, LogItTheme.typography.caption, colors.textSecondary)
            LogItText(value, LogItTheme.typography.bodyStrong, colors.textPrimary)
        }
        LogItIcon(Res.drawable.ic_calendar_20, colors.textPrimary, Modifier.size(20.dp))
    }
}
