package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import org.jetbrains.compose.resources.DrawableResource

/**
 * Titled list section from Figma 148:11061: overline title, a card with the rows and an optional
 * footnote below the card.
 */
@Composable
fun ListSection(
    title: String,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LogItTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LogItText(
            title.uppercase(),
            LogItTheme.typography.overline,
            colors.textSecondary,
            Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp),
        )
        LogItCard(content = content)
        footnote?.let {
            LogItText(it, LogItTheme.typography.caption, colors.textTertiary, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
        }
    }
}

/** Round avatar with initials (Figma `Avatar`, 44 dp with Body Strong, 32 dp with Caption Strong). */
@Composable
fun Avatar(
    initials: String,
    background: Color,
    contentColor: Color,
    size: Dp = 44.dp,
    textStyle: TextStyle = LogItTheme.typography.bodyStrong,
) {
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        LogItText(initials, textStyle, contentColor)
    }
}

/** Initials of a name: first letters of the first and last name, uppercase. */
fun initialsOf(firstName: String, lastName: String): String =
    listOf(firstName, lastName).mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }.joinToString("")

/** Status pill (Figma `Chip`, e.g. "Pending"): soft background, 14 dp icon, caption strong. */
@Composable
fun StatusChip(text: String, background: Color, contentColor: Color, icon: DrawableResource? = null) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { LogItIcon(it, contentColor, Modifier.size(14.dp)) }
        LogItText(text, LogItTheme.typography.captionStrong, contentColor)
    }
}

/**
 * Small filled action pill (Figma `Action`, e.g. "Resend"): `accent/secondary` in the client list,
 * `accent/primary` on the coach home ([primary]), always with white content.
 */
@Composable
fun ActionChip(text: String, icon: DrawableResource, onClick: () -> Unit, primary: Boolean = false) {
    val colors = LogItTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (primary) colors.accentPrimary else colors.accentSecondary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(icon, colors.textOnSecondary, Modifier.size(14.dp))
        LogItText(text, LogItTheme.typography.captionStrong, colors.textOnSecondary)
    }
}

/**
 * List row with an avatar, name, caption and trailing content (Figma 148:11137 invite rows and
 * 148:11157 client rows). [onClick] makes the whole row tappable.
 */
@Composable
fun PersonRow(
    name: String,
    avatar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(name, LogItTheme.typography.bodyStrong, colors.textPrimary)
            caption?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary) }
        }
        trailing?.invoke(this)
    }
}

/** Shows [items] separated by dividers, as in the Figma list cards. */
@Composable
fun <T> ColumnScope.DividedItems(items: List<T>, item: @Composable (T) -> Unit) {
    items.forEachIndexed { index, value ->
        if (index > 0) LogItDivider()
        item(value)
    }
}
