package com.logit.app.invite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clipboard_20
import com.logit.app.resources.ic_dumbbell_20
import com.logit.app.resources.ic_message_20
import com.logit.app.resources.ic_user_14
import org.jetbrains.compose.resources.DrawableResource

/**
 * Accept invite, Figma 144:9803 (UC01 3). The consent sentence with links above the button is
 * the derived state of the Clarifications (FR-013): accepting the invite is the consent.
 */
@Composable
fun AcceptInviteScreen(coachFirstName: String, onAccept: () -> Unit, onOpenTerms: () -> Unit, onOpenPrivacy: () -> Unit) {
    val colors = LogItTheme.colors
    LogItScreen(
        spacing = 20.dp,
        contentTopPadding = 24.dp,
        footer = {
            ConsentSentence(onOpenTerms, onOpenPrivacy)
            LogItButton("Accept invite", onAccept)
        },
    ) {
        InviteHero(coachFirstName)
        LogItText(
            "Accept to see your training plans, log your workouts and share feedback with $coachFirstName.",
            LogItTheme.typography.body,
            colors.textSecondary,
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
        // The cards share the height of the tallest one (titles wrap differently).
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureCard(Res.drawable.ic_clipboard_20, "Training plans", Modifier.weight(1f).fillMaxHeight())
            FeatureCard(Res.drawable.ic_dumbbell_20, "Log workouts", Modifier.weight(1f).fillMaxHeight())
            FeatureCard(Res.drawable.ic_message_20, "Share feedback", Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** Dark hero with the coach's initial, the invitation and the "Your coach" chip (Figma 144:9805). */
@Composable
private fun InviteHero(coachFirstName: String) {
    val colors = LogItTheme.colors
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(colors.bgHero)) {
        Canvas(Modifier.matchParentSize()) {
            // Figma: 260 dp primary glow at (140, -90), 180 dp secondary glow at (-60, 160), blur 35.
            drawHeroGlow(colors.accentPrimary, Offset(270.dp.toPx(), 40.dp.toPx()), 200.dp.toPx())
            drawHeroGlow(colors.accentSecondary, Offset(30.dp.toPx(), 250.dp.toPx()), 160.dp.toPx())
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(colors.accentSecondary)
                    .border(4.dp, colors.textOnHero, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                LogItText(coachFirstName.take(1).uppercase(), LogItTheme.typography.displayL, colors.textOnAccent)
            }
            LogItText(
                "$coachFirstName invited you to train together",
                LogItTheme.typography.numberM,
                colors.textOnHero,
                Modifier.fillMaxWidth(),
                TextAlign.Center,
            )
            StatusChip("Your coach", colors.accentSecondary, colors.textOnSecondary, Res.drawable.ic_user_14)
        }
    }
}

@Composable
private fun FeatureCard(icon: DrawableResource, title: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.cardShadow(shape).clip(shape).background(colors.bgSurface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, size = 40.dp, iconSize = 20.dp, radius = 12.dp)
        LogItText(title, LogItTheme.typography.captionStrong, colors.textPrimary, Modifier.fillMaxWidth(), TextAlign.Center)
    }
}

/** "Accepting the invite, you agree to the Terms of use and Privacy policy" (research R7). */
@Composable
private fun ConsentSentence(onOpenTerms: () -> Unit, onOpenPrivacy: () -> Unit) {
    val colors = LogItTheme.colors
    val linkStyle = TextLinkStyles(SpanStyle(color = colors.accentPrimary))
    BasicText(
        buildAnnotatedString {
            append("Accepting the invite, you agree to the ")
            withLink(LinkAnnotation.Clickable("terms", linkStyle) { onOpenTerms() }) { append("Terms of use") }
            append(" and ")
            withLink(LinkAnnotation.Clickable("privacy", linkStyle) { onOpenPrivacy() }) { append("Privacy policy") }
            append(".")
        },
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        style = LogItTheme.typography.caption.copy(color = colors.textSecondary, textAlign = TextAlign.Center),
    )
}
