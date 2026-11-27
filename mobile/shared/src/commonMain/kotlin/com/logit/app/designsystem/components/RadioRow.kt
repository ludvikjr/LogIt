package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme

/** A row of a single choice list with a title, a subtitle and the radio (Figma 184:11948, 395:16026). */
@Composable
fun RadioRow(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onClick).semantics { this.selected = selected }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
            subtitle?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary) }
        }
        // Figma `Radio`: 24 dp; selected is a 7 dp `accent/primary` ring, otherwise a 1.5 dp `border/subtle` one.
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(colors.bgSurface)
                .border(if (selected) 7.dp else 1.5.dp, if (selected) colors.accentPrimary else colors.borderSubtle, CircleShape),
        )
    }
}
