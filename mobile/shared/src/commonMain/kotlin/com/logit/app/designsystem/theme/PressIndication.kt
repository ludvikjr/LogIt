package com.logit.app.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Press feedback of every clickable element: a tint of [color] over the element while it is pressed,
 * fading out after release. A short tap still shows the full tint before it fades, so the feedback
 * is visible on both platforms. The tint has rounded corners, so text links and rows without their
 * own shape get a soft highlight; shaped elements clip it (`clip` before `clickable`).
 */
internal data class PressIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource, color)
}

private class PressNode(private val interactionSource: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
    private val strength = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> strength.animateTo(1f, tween(PRESS_IN_MS))
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        if (strength.value < 1f) strength.animateTo(1f, tween(PRESS_IN_MS))
                        strength.animateTo(0f, tween(PRESS_OUT_MS))
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val value = strength.value
        if (value > 0f) drawRoundRect(color.copy(alpha = color.alpha * value), cornerRadius = CornerRadius(CORNER.toPx()))
    }

    private companion object {
        const val PRESS_IN_MS = 70
        const val PRESS_OUT_MS = 220
        val CORNER = 10.dp
    }
}
