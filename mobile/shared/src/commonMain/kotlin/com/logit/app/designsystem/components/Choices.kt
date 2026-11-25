package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_plus_16
import org.jetbrains.compose.resources.DrawableResource

/**
 * "− value +" stepper (Figma 153:11358 "Length", 154:11383 adjustment steppers): a `bg/inset`
 * minus circle, the value and an `accent/primary-soft` plus circle. A side at its limit is dimmed.
 */
@Composable
fun Stepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    highlighted: Boolean = false,
    buttonSize: Dp = 30.dp,
    label: String = "",
) {
    val colors = LogItTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(buttonSize)
                .alpha(if (canDecrease) 1f else 0.4f)
                .clip(CircleShape)
                .background(colors.bgInset)
                .clickable(enabled = canDecrease, role = Role.Button, onClick = onDecrease)
                .semantics { contentDescription = "Decrease $label".trim() },
            contentAlignment = Alignment.Center,
        ) {
            LogItText("−", LogItTheme.typography.bodyStrong, colors.textPrimary)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            LogItText(value, LogItTheme.typography.bodyStrong, if (highlighted) colors.accentSecondary else colors.textPrimary)
            suffix?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary) }
        }
        Box(
            Modifier
                .size(buttonSize)
                .alpha(if (canIncrease) 1f else 0.4f)
                .clip(CircleShape)
                .background(colors.accentPrimarySoft)
                .clickable(enabled = canIncrease, role = Role.Button, onClick = onIncrease)
                .semantics { contentDescription = "Increase $label".trim() },
            contentAlignment = Alignment.Center,
        ) {
            LogItIcon(Res.drawable.ic_plus_16, colors.accentPrimary, Modifier.size(16.dp))
        }
    }
}

/**
 * Segmented control: a `bg/inset` track with the selected segment on `bg/surface` with the card
 * shadow (Figma 154:11383 workout switch), or, when [accent], on `accent/primary` (Goal | Cap,
 * Figma 334:13445).
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    compact: Boolean = false,
) {
    val colors = LogItTheme.colors
    val radius = if (compact) 8.dp else 12.dp
    Row(
        modifier.clip(RoundedCornerShape(radius)).background(colors.bgInset).padding(if (compact) 2.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            val shape = RoundedCornerShape(radius - 2.dp)
            Box(
                Modifier
                    .then(if (compact) Modifier else Modifier.weight(1f))
                    .then(if (isSelected && !accent) Modifier.cardShadow(shape) else Modifier)
                    .clip(shape)
                    .background(
                        when {
                            !isSelected -> colors.bgInset
                            accent -> colors.accentPrimary
                            else -> colors.bgSurface
                        },
                    )
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 3.dp else 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                LogItText(
                    option,
                    if (compact) LogItTheme.typography.micro else LogItTheme.typography.captionStrong,
                    when {
                        isSelected && accent -> colors.textOnAccent
                        isSelected -> colors.textPrimary
                        else -> colors.textSecondary
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Selectable chip of the filter (Figma 225:12527): selected on `accent/primary` with on-accent
 * content, otherwise on `bg/surface` with a `border/subtle` outline and secondary text.
 */
@Composable
fun FilterChip(text: String, selected: Boolean, onClick: () -> Unit, icon: DrawableResource? = null) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(999.dp)
    val content = if (selected) colors.textOnAccent else colors.textSecondary
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) colors.accentPrimary else colors.bgSurface)
            .then(if (selected) Modifier else Modifier.border(1.dp, colors.borderSubtle, shape))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { LogItIcon(it, content, Modifier.size(16.dp)) }
        LogItText(text, LogItTheme.typography.captionStrong, content)
    }
}

/** Overline with a count on the right ("EXERCISE TYPE" … "1 selected"). */
@Composable
fun SectionHeader(title: String, trailing: String? = null) {
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        LogItText(title.uppercase(), LogItTheme.typography.overline, colors.textSecondary, Modifier.weight(1f))
        trailing?.let { LogItText(it, LogItTheme.typography.caption, colors.textTertiary) }
    }
}
