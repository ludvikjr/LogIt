package com.logit.app.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_chevron_right_17

/**
 * Dark hero card with an overline, a title and a caption (Figma 330:13151 and the derived 005
 * states 345:13681, 345:13725). With [onClick] it opens something and shows a round chevron.
 */
@Composable
fun PlanHeroCard(overline: String, title: String, text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind { drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 20.dp.toPx()), 170.dp.toPx()) }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LogItText(overline.uppercase(), LogItTheme.typography.overline, colors.accentSecondary)
            LogItText(title, LogItTheme.typography.title1, colors.textOnHero)
            LogItText(text, LogItTheme.typography.caption, colors.textOnHeroMuted, Modifier.fillMaxWidth())
        }
        if (onClick != null) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(colors.textOnAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_chevron_right_17, colors.textOnAccent, Modifier.size(17.dp))
            }
        }
    }
}

/** "Next block" card of an upcoming block (Figma 333:13415, 345:14027). */
@Composable
fun NextBlockCard(name: String, caption: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 16.dp) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip("Next block", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_calendar_14)
                LogItText(name, LogItTheme.typography.title2, colors.textPrimary)
                LogItText(caption, LogItTheme.typography.caption, colors.textSecondary)
            }
            Box(Modifier.size(32.dp).clip(CircleShape).background(colors.bgInset), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_chevron_right_17, colors.textSecondary, Modifier.size(17.dp))
            }
        }
    }
}

/** Row of equal rounded segments, e.g. the weeks of a block or the workouts of a week (Figma `Progress`). */
@Composable
fun SegmentedProgress(segments: List<Color>, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        segments.forEach { color ->
            Box(Modifier.weight(1f).height(height).clip(RoundedCornerShape(height / 2)).background(color))
        }
    }
}

/** Completion ring with a label in the middle (Figma `Ring` of 128:9310 and 132:9577). */
@Composable
fun CompletionRing(
    fraction: Float,
    label: String,
    track: Color,
    progress: Color,
    labelColor: Color,
    size: Dp,
    strokeWidth: Dp,
    labelStyle: TextStyle = LogItTheme.typography.captionStrong,
    /** A second line under the label, e.g. "21 / 24" (Figma "Completed" hero 132:9991). */
    caption: String? = null,
    captionColor: Color = labelColor,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            if (fraction > 0f) {
                drawArc(progress, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogItText(label, labelStyle, labelColor)
            caption?.let { LogItText(it, LogItTheme.typography.micro, captionColor) }
        }
    }
}

/** Large section title above content, e.g. "Past weeks", "Exercises" (Figma `Section title`). */
@Composable
fun ContentSectionTitle(text: String, modifier: Modifier = Modifier) {
    LogItText(text, LogItTheme.typography.title1, LogItTheme.colors.textPrimary, modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp))
}
