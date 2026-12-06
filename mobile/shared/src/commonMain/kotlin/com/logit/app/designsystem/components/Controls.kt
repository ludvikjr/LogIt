package com.logit.app.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.designsystem.theme.LogItEffects.glowShadow
import com.logit.app.resources.ic_check_20
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_16
import com.logit.app.resources.ic_chevron_left_20
import com.logit.app.resources.ic_dumbbell_22
import org.jetbrains.compose.resources.DrawableResource

/**
 * Nav bar with a round back button and a centered title (Figma 180:11861). With [onConfirm] it
 * shows the `accent/primary` confirm circle with `icon/check` on the right (Figma 153:11358).
 */
@Composable
fun LogItTopBar(title: String, onBack: () -> Unit, onConfirm: (() -> Unit)? = null, confirmEnabled: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(Res.drawable.ic_chevron_left_20, onClick = onBack)
        LogItText(title, LogItTheme.typography.bodyStrong, LogItTheme.colors.textPrimary)
        if (onConfirm != null) {
            Box(
                Modifier
                    .size(44.dp)
                    .then(if (confirmEnabled) Modifier.glowShadow(CircleShape) else Modifier)
                    .clip(CircleShape)
                    .background(LogItTheme.colors.accentPrimary.copy(alpha = if (confirmEnabled) 1f else 0.4f))
                    .clickable(enabled = confirmEnabled, role = Role.Button, onClick = onConfirm)
                    .semantics { contentDescription = "Confirm" },
                contentAlignment = Alignment.Center,
            ) {
                LogItIcon(Res.drawable.ic_check_20, LogItTheme.colors.textOnAccent, Modifier.size(20.dp))
            }
        } else {
            Spacer(Modifier.width(44.dp).height(1.dp))
        }
    }
}

/** Round 44 dp surface button with a 20 dp icon and `Redesign/Card` shadow (Figma `Icon button`). */
@Composable
fun RoundIconButton(icon: DrawableResource, onClick: () -> Unit, iconSize: Dp = 20.dp) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .cardShadow(CircleShape)
            .clip(CircleShape)
            .background(LogItTheme.colors.bgSurface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LogItIcon(icon, LogItTheme.colors.textPrimary, Modifier.size(iconSize))
    }
}

/** iOS-style switch, 51 × 31 dp, accent track when on (Figma `Toggle` 180:11912). */
@Composable
fun LogItSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    val track by animateColorAsState(if (checked) colors.accentPrimary else colors.borderSubtle)
    val thumbOffset by animateDpAsState(if (checked) 22.dp else 2.dp)
    Box(
        modifier = modifier.size(width = 51.dp, height = 31.dp).clip(RoundedCornerShape(15.5.dp)).background(track),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .cardShadow(CircleShape)
                .clip(CircleShape)
                .background(colors.bgSurface),
        )
    }
}

/** "I also train myself" card with the switch (Figma 180:11904); the whole card toggles. */
@Composable
fun OwnTrainingCard(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Res.drawable.ic_dumbbell_22, colors.accentSecondary, colors.accentSecondarySoft, 44.dp, 22.dp, 14.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(description, LogItTheme.typography.caption, colors.textSecondary)
            }
            LogItSwitch(checked)
        }
    }
}

/**
 * Confirmation that the user has read the Privacy Policy, with the link to it (Figma 180:11918,
 * 001 FR-010). [isError] marks a missing confirmation after a submit attempt (UC11 5b); [required]
 * adds the asterisk used for required fields.
 */
@Composable
fun ConsentCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    isError: Boolean = false,
    required: Boolean = false,
) {
    val colors = LogItTheme.colors
    val linkStyle = TextLinkStyles(SpanStyle(color = colors.accentPrimary))
    val text = buildAnnotatedString {
        append("I have read the ")
        withLink(LinkAnnotation.Clickable("privacy", linkStyle) { onOpenPrivacy() }) { append("Privacy policy") }
        if (required) withStyle(SpanStyle(color = colors.statusDanger)) { append(" *") }
    }
    CheckboxRow(checked, onCheckedChange, text, isError)
}

/**
 * The explicit consent to the processing of health data (Figma 423:16406, 423:16411; constitution
 * III): "I consent to the processing of my health data ([data])".
 */
@Composable
fun HealthDataConsentCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    data: String,
    isError: Boolean = false,
    required: Boolean = false,
) {
    val colors = LogItTheme.colors
    val text = buildAnnotatedString {
        append("I consent to the processing of my health data ($data)")
        if (required) withStyle(SpanStyle(color = colors.statusDanger)) { append(" *") }
    }
    CheckboxRow(checked, onCheckedChange, text, isError)
}

@Composable
private fun CheckboxRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, text: AnnotatedString, isError: Boolean) {
    val colors = LogItTheme.colors
    val box = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(box)
                .background(if (checked) colors.accentPrimary else colors.bgSurface)
                .then(
                    if (checked) Modifier else Modifier.border(1.5.dp, if (isError) colors.statusDanger else colors.borderSubtle, box),
                )
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) LogItIcon(Res.drawable.ic_check_16, colors.textOnAccent, Modifier.size(16.dp))
        }
        BasicText(
            text,
            Modifier.weight(1f),
            style = LogItTheme.typography.caption.copy(color = if (isError) colors.statusDanger else colors.textSecondary),
        )
    }
}
