package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import org.jetbrains.compose.resources.DrawableResource

/**
 * Empty state with a dashed outline (Figma 153:11358, 153:11462): `accent/primary` dashes at 35 %
 * (or `status/danger` on [error], Figma 333:13654), radius 22, an icon tile, title and text,
 * and optional content such as a button.
 */
@Composable
fun EmptyState(
    icon: DrawableResource,
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    error: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    val dash = if (error) colors.statusDanger else colors.accentPrimary.copy(alpha = 0.35f)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.bgSurface)
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = dash,
                    topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                )
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, size = 56.dp, iconSize = 28.dp, radius = 18.dp)
        title?.let { LogItText(it, LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.fillMaxWidth(), TextAlign.Center) }
        LogItText(text, LogItTheme.typography.caption, colors.textSecondary, Modifier.fillMaxWidth(), TextAlign.Center)
        content?.invoke(this)
    }
}
