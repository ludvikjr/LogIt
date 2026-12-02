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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import org.jetbrains.compose.resources.DrawableResource

/**
 * A selectable format card (Figma 184:11993): icon tile, radio, title and description; the
 * selected card has a 1.5 dp `accent/primary` outline and an `accent/primary-soft` tile, the other
 * an `accent/tertiary-soft` tile.
 */
@Composable
fun FormatCard(icon: DrawableResource, title: String, description: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .cardShadow(shape)
            .clip(shape)
            .background(colors.bgSurface)
            .then(if (selected) Modifier.border(1.5.dp, colors.accentPrimary, shape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon,
                tint = if (selected) colors.accentPrimary else colors.textSecondary,
                background = if (selected) colors.accentPrimarySoft else colors.accentTertiarySoft,
                size = 40.dp,
                iconSize = 20.dp,
                radius = 12.dp,
            )
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(colors.bgSurface)
                    .border(if (selected) 7.dp else 1.5.dp, if (selected) colors.accentPrimary else colors.borderSubtle, CircleShape),
            )
        }
        LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
        LogItText(description, LogItTheme.typography.caption, colors.textSecondary)
    }
}
