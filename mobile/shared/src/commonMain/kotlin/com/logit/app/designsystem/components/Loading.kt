package com.logit.app.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import kotlinx.coroutines.delay

/** A load shorter than this shows no indicator, so a fast response does not make it flash. */
private const val INDICATOR_DELAY_MS = 150L

/**
 * Loading indicator (Figma "Loading indicator", 417:15993): a 28 dp `accent/primary` arc turning on
 * an `accent/primary-soft` track, centered with 48 dp above and below. It fades in after a short
 * delay.
 */
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier, verticalPadding: Dp = 48.dp) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(INDICATOR_DELAY_MS)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(200))
    val rotation by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)))
    val colors = LogItTheme.colors
    Box(
        modifier.fillMaxWidth().padding(vertical = verticalPadding).semantics { contentDescription = "Loading" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp).graphicsLayer { this.alpha = alpha; rotationZ = rotation }) {
            val width = 3.dp.toPx()
            val topLeft = Offset(width / 2, width / 2)
            val arcSize = Size(size.width - width, size.height - width)
            drawArc(colors.accentPrimarySoft, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width))
            drawArc(colors.accentPrimary, -90f, 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width, cap = StrokeCap.Round))
        }
    }
}

/**
 * Sections that load on their own but appear together: until [ready] the [content] is composed
 * invisibly (so its sections can start loading) and the indicator shows; then the content fades in
 * as a whole instead of each section popping in.
 */
@Composable
fun LoadingGate(ready: Boolean, modifier: Modifier = Modifier, spacing: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val alpha by animateFloatAsState(if (ready) 1f else 0f, tween(260))
    Box(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha },
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        if (!ready) LoadingIndicator(Modifier.align(Alignment.TopCenter))
    }
}
