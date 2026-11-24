package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.glowShadow
import com.logit.app.designsystem.theme.LogItTheme
import org.jetbrains.compose.resources.DrawableResource

/** Variants of the Figma `Button` component (126:9456). */
enum class ButtonStyle { Primary, Dark, Secondary, Destructive }

/**
 * Full-width 56 dp button from Figma. While [loading] the label is replaced by "…" and clicks
 * are ignored, so a form cannot be submitted twice.
 */
@Composable
fun LogItButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    icon: DrawableResource? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = LogItTheme.colors
    val (background, content) = when (style) {
        ButtonStyle.Primary -> colors.accentPrimary to colors.textOnAccent
        ButtonStyle.Dark -> colors.bgHero to colors.textOnHero
        ButtonStyle.Secondary -> colors.bgInset to colors.textPrimary
        ButtonStyle.Destructive -> colors.statusDangerSoft to colors.statusDanger
    }
    val shape = RoundedCornerShape(18.dp)
    val active = enabled && !loading
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(if (style == ButtonStyle.Primary && active) Modifier.glowShadow(shape) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(background)
            .clickable(enabled = active, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null && !loading) LogItIcon(icon, content, Modifier.size(18.dp))
        LogItText(if (loading) "…" else text, LogItTheme.typography.title2, content)
    }
}

/** Centered "question + link" line under a button ("Already have an account? Log in"). */
@Composable
fun TextLinkLine(question: String, link: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        LogItText(question, LogItTheme.typography.caption, LogItTheme.colors.textSecondary)
        LogItText(
            link,
            LogItTheme.typography.captionStrong,
            LogItTheme.colors.accentPrimary,
            Modifier.clickable(role = Role.Button, onClick = onClick),
        )
    }
}
