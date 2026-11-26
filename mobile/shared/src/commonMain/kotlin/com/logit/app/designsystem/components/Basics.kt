package com.logit.app.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_mail_14
import com.logit.app.resources.ic_mail_18
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** An `icon/...` vector from Figma, tinted with a theme color. Icons are decorative (no description). */
@Composable
fun LogItIcon(icon: DrawableResource, tint: Color, modifier: Modifier = Modifier) {
    Image(painterResource(icon), contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = modifier)
}

@Composable
fun LogItText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    BasicText(text, modifier, style.copy(color = color, textAlign = textAlign ?: TextAlign.Unspecified))
}

/** Overline / title / subtitle block used at the top of most screens. */
@Composable
fun ScreenHeading(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    subtitle: String? = null,
    overlineColor: Color = LogItTheme.colors.accentPrimary,
    centered: Boolean = false,
) {
    val align = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        overline?.let { LogItText(it.uppercase(), LogItTheme.typography.overline, overlineColor) }
        LogItText(title, LogItTheme.typography.displayL, LogItTheme.colors.textPrimary, Modifier.fillMaxWidth(), align)
        subtitle?.let {
            LogItText(it, LogItTheme.typography.body, LogItTheme.colors.textSecondary, Modifier.fillMaxWidth(), align)
        }
    }
}

/** White card with `Redesign/Card` shadow, radius 22. */
@Composable
fun LogItCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 4.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardShadow(shape)
            .clip(shape)
            .background(LogItTheme.colors.bgSurface)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        content = content,
    )
}

/** Rounded square with a soft background holding an icon. */
@Composable
fun IconTile(icon: DrawableResource, tint: Color, background: Color, size: Dp, iconSize: Dp, radius: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        LogItIcon(icon, tint, Modifier.size(iconSize))
    }
}

/** Card row with an icon tile, title, subtitle and a chevron (login "I'm a coach", first steps). */
@Composable
fun NavigationRow(
    title: String,
    subtitle: String,
    icon: DrawableResource,
    iconTint: Color,
    iconBackground: Color,
    onClick: () -> Unit,
    tileSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tileRadius: Dp = 14.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, iconTint, iconBackground, tileSize, iconSize, tileRadius)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.bodyStrong, LogItTheme.colors.textPrimary)
            LogItText(subtitle, LogItTheme.typography.caption, LogItTheme.colors.textSecondary)
        }
        LogItIcon(Res.drawable.ic_chevron_right_18, LogItTheme.colors.textTertiary, Modifier.size(18.dp))
    }
}

@Composable
fun LogItDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LogItTheme.colors.borderSubtle))
}

/** Grey information note with a mail icon (login screen, invite information). */
@Composable
fun InfoNote(text: String, modifier: Modifier = Modifier, icon: DrawableResource = Res.drawable.ic_mail_18) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LogItTheme.colors.accentTertiarySoft)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LogItIcon(icon, LogItTheme.colors.accentTertiary, Modifier.size(18.dp))
        LogItText(text, LogItTheme.typography.caption, LogItTheme.colors.accentTertiary, Modifier.weight(1f))
    }
}

/** Pill with a small mail icon ("Watch your inbox"). */
@Composable
fun MailChip(text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(LogItTheme.colors.accentPrimarySoft)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(Res.drawable.ic_mail_14, LogItTheme.colors.accentPrimary, Modifier.size(14.dp))
        LogItText(text, LogItTheme.typography.captionStrong, LogItTheme.colors.accentPrimary)
    }
}

/** Divider with a centered caption ("New here?"). */
@Composable
fun LabeledDivider(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItDivider(Modifier.weight(1f))
        LogItText(text, LogItTheme.typography.captionStrong, LogItTheme.colors.textTertiary)
        LogItDivider(Modifier.weight(1f))
    }
}
