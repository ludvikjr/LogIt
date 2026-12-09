package com.logit.app.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_alert_14
import com.logit.app.resources.ic_check_14
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_message_20
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_flame_14
import com.logit.app.resources.ic_send_18
import org.jetbrains.compose.resources.DrawableResource

/** A pill action of the review cards, primary or soft (Figma 261:13816, 261:13819). */
@Composable
fun PillAction(text: String, icon: DrawableResource, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, enabled: Boolean = true) {
    val colors = LogItTheme.colors
    val content = if (primary) colors.textOnAccent else colors.accentPrimary
    val background = if (primary) colors.accentPrimary else colors.accentPrimarySoft
    Row(
        modifier.clip(RoundedCornerShape(999.dp))
            .background(if (enabled) background else background.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(icon, content, Modifier.size(16.dp))
        LogItText(text, LogItTheme.typography.captionStrong, content)
    }
}

/** The exercise label in a 32 dp circle (Figma 261:13794). */
@Composable
fun ExerciseBadge(label: String) {
    val colors = LogItTheme.colors
    Box(Modifier.size(32.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
        LogItText(label, LogItTheme.typography.captionStrong, colors.textOnAccent)
    }
}

/** "RPE 8 · Hard" chip of the actual RPE (Figma 261:13799). */
@Composable
fun RpeChip(rpe: Int) {
    val colors = LogItTheme.colors
    StatusChip(ReviewRules.rpe(rpe), colors.accentTertiarySoft, colors.accentTertiary, Res.drawable.ic_flame_14)
}

/**
 * A comment with a 24 dp avatar (Figma 261:13802, 324:17186): the client's in `bg/inset`, the
 * coach's in `accent/secondary-soft`. An unsent comment is faded (Figma 361:15139). The meta line
 * below it shows when it was sent, or that it was not sent.
 */
@Composable
fun CommentBubble(initial: String, text: String, coach: Boolean, meta: String? = null, unsent: Boolean = false) {
    val colors = LogItTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar(
                initial,
                if (coach) colors.accentSecondary else colors.accentPrimary,
                if (coach) colors.textOnSecondary else colors.textOnAccent,
                size = 24.dp,
                textStyle = LogItTheme.typography.micro,
            )
            Box(
                Modifier.weight(1f).alpha(if (unsent) 0.6f else 1f).clip(RoundedCornerShape(14.dp))
                    .background(if (coach) colors.accentSecondarySoft else colors.bgInset)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                LogItText(text, LogItTheme.typography.body, colors.textPrimary)
            }
        }
        if (meta != null) {
            Row(Modifier.padding(start = 32.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (unsent) LogItIcon(Res.drawable.ic_alert_14, colors.statusDanger, Modifier.size(14.dp))
                LogItText(meta, LogItTheme.typography.caption, if (unsent) colors.statusDanger else colors.textSecondary)
            }
        }
    }
}

/** A client comment as a quotation (Figma 195:12248, 261:13806). */
fun quoted(text: String) = "“$text”"

/**
 * The change request of an exercise (Figma 361:15409, 361:15683, 147:10576): "{exercise} instead",
 * "Pending" or "Answered" and the reason.
 */
@Composable
fun ChangeRequestCard(proposedName: String, reason: String?, answered: Boolean, subtitle: String? = null, background: androidx.compose.ui.graphics.Color = LogItTheme.colors.bgInset) {
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(background).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_send_18, colors.accentSecondary, colors.accentSecondarySoft, 40.dp, 18.dp, 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText("$proposedName instead", LogItTheme.typography.bodyStrong, colors.textPrimary)
                subtitle?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary) }
            }
            if (answered) StatusChip("Answered", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_check_14)
            else StatusChip("Pending", colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_clock_14)
        }
        reason?.let { LogItText(quoted(it), LogItTheme.typography.caption, colors.textSecondary) }
    }
}

/** An exercise card of the review (Figma 261:13792): badge, name, prescription, the RPE chip and the content below. */
@Composable
fun ReviewExerciseCard(label: String, name: String, prescription: String, rpe: Int?, onOpen: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExerciseBadge(label)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText(prescription, LogItTheme.typography.caption, colors.textSecondary)
                }
                rpe?.let { RpeChip(it) }
            }
            content()
        }
    }
}

/** "{coach} reviewed your workout" hero of the coach feedback (Figma 195:12301). */
@Composable
fun CoachMessageCard(coachName: String, subtitle: String, text: String) {
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.bgHero)
            .drawBehind {
                drawHeroGlow(colors.accentSecondary, Offset(size.width - 60.dp.toPx(), 20.dp.toPx()), 140.dp.toPx())
                drawHeroGlow(colors.accentPrimary, Offset(40.dp.toPx(), 160.dp.toPx()), 140.dp.toPx())
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(coachName.take(1), colors.accentSecondary, colors.textOnSecondary, size = 40.dp)
            Column(Modifier.weight(1f)) {
                LogItText("$coachName reviewed your workout", LogItTheme.typography.bodyStrong, colors.textOnHero)
                LogItText(subtitle, LogItTheme.typography.caption, colors.textOnHeroMuted)
            }
        }
        LogItText(text, LogItTheme.typography.body, colors.textOnHero)
    }
}

/** The feedback entry of the workout summary and recent activity (Figma 361:16649, 366:15180). */
@Composable
fun FeedbackEntryCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    icon: org.jetbrains.compose.resources.DrawableResource = Res.drawable.ic_message_20,
) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 14.dp, modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 22.dp, 14.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(subtitle, LogItTheme.typography.caption, colors.textSecondary)
            }
            trailing?.invoke() ?: LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
        }
    }
}
