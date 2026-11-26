package com.logit.app.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_18
import org.jetbrains.compose.resources.DrawableResource

/** Dialogs fade in from a slightly smaller size. */
val DialogEnter: EnterTransition = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.94f)

/** Popover menus grow out of their anchor at the top end. */
val PopoverEnter: EnterTransition = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.9f, transformOrigin = TransformOrigin(1f, 0f))

/** Bottom panels (the date wheel) slide up. */
val SheetPanelEnter: EnterTransition = slideInVertically(tween(SHEET_TRANSITION_MS, easing = FastOutSlowInEasing)) { it }

/**
 * Plays [enter] once when an overlay is first shown. Overlays are removed by their caller, so they
 * have no exit animation.
 */
@Composable
fun Appear(enter: EnterTransition = DialogEnter, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(state, enter = enter, exit = ExitTransition.None) { content() }
}

/**
 * Confirmation dialog of the Figma frames (146:10576, 255:12549, 336:13674): surface card with
 * `Redesign/Float`, radius 24, an icon tile, title, text and two full-width buttons.
 */
@Composable
fun LogItDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    onDismiss: () -> Unit,
    icon: DrawableResource? = null,
    iconTint: Color = LogItTheme.colors.statusDanger,
    iconBackground: Color = LogItTheme.colors.statusDangerSoft,
    confirmStyle: ButtonStyle = ButtonStyle.Destructive,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Dialog(onDismissRequest = onDismiss) {
        Appear {
            Column(
                Modifier.width(300.dp).floatShadow(shape).clip(shape).background(colors.bgSurface).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon?.let { IconTile(it, iconTint, iconBackground, size = 56.dp, iconSize = 26.dp, radius = 18.dp) }
                LogItText(title, LogItTheme.typography.title2, colors.textPrimary, Modifier.fillMaxWidth(), TextAlign.Center)
                LogItText(text, LogItTheme.typography.caption, colors.textSecondary, Modifier.fillMaxWidth(), TextAlign.Center)
                LogItButton(confirmText, onConfirm, Modifier.padding(top = 6.dp), style = confirmStyle)
                LogItButton(dismissText, onDismiss, style = ButtonStyle.Secondary)
            }
        }
    }
}

/** One item of a [PopoverMenu]. */
data class MenuItem(
    val text: String,
    val icon: DrawableResource,
    val onClick: () -> Unit,
    val danger: Boolean = false,
    val selected: Boolean = false,
)

/**
 * Popover menu (Figma 255:12517 exercise menu, 149:11237 unit menu): surface card with
 * `Redesign/Float`, radius 20, rows with an 18 dp icon; the selected row on `accent/primary-soft`
 * with a check. Shown below the anchor it is placed next to, aligned to its end.
 */
@Composable
fun PopoverMenu(items: List<MenuItem>, onDismiss: () -> Unit, offset: IntOffset = IntOffset(0, 0)) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Popup(alignment = Alignment.TopEnd, offset = offset, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Appear(PopoverEnter) {
            Column(Modifier.width(230.dp).padding(8.dp).floatShadow(shape).clip(shape).background(colors.bgSurface).padding(6.dp)) {
                items.forEach { item ->
                    val tint = when {
                        item.danger -> colors.statusDanger
                        item.selected -> colors.accentPrimary
                        else -> colors.textPrimary
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (item.selected) colors.accentPrimarySoft else colors.bgSurface)
                            .clickable(role = Role.Button) { item.onClick() }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LogItIcon(item.icon, if (item.danger || item.selected) tint else colors.textSecondary, Modifier.size(18.dp))
                        LogItText(
                            item.text,
                            if (item.selected) LogItTheme.typography.bodyStrong else LogItTheme.typography.body,
                            tint,
                            Modifier.weight(1f),
                        )
                        if (item.selected) LogItIcon(Res.drawable.ic_check_18, colors.accentPrimary, Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
