package com.logit.app.designsystem.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.glowShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_x_24

/** Duration of the sheet's backdrop fade and panel slide. */
const val SHEET_TRANSITION_MS = 340

/**
 * Easing of screen and sheet transitions, close to the iOS navigation curve: fast at the start,
 * long soft settle at the end.
 */
val LogItEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Visibility scope of the navigation destination that shows a sheet; when set, the panel slides up
 * on enter and down on exit while the destination fades the backdrop.
 */
val LocalSheetTransition = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Modal sheet from Figma 149:10835: dimmed backdrop (`bg/hero` at 50 %), canvas sheet with 28 dp
 * top corners, a handle, a header with a round close button and a centered title, scrollable
 * content (14 dp spacing) and a footer pinned above the keyboard and home indicator. [onConfirm]
 * adds the round accent check button on the right of the header (Figma 147:10461).
 */
@Composable
fun LogItSheet(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LogItTheme.colors
    val transition = LocalSheetTransition.current
    val slide = transition?.run {
        Modifier.animateEnterExit(
            enter = slideInVertically(tween(SHEET_TRANSITION_MS, easing = LogItEasing)) { it },
            exit = slideOutVertically(tween(SHEET_TRANSITION_MS, easing = LogItEasing)) { it },
        )
    } ?: Modifier
    Box(modifier.fillMaxSize().background(colors.bgCanvas).background(colors.bgHero.copy(alpha = 0.5f))) {
        Column(
            Modifier
                .then(slide)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.bgCanvas)
                .imePadding(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(40.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(colors.borderSubtle))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundIconButton(Res.drawable.ic_x_24, onClick = onClose, iconSize = 20.dp)
                    LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
                    if (onConfirm != null) {
                        Box(
                            Modifier.size(44.dp).glowShadow(CircleShape).clip(CircleShape).background(colors.accentPrimary)
                                .clickable(role = Role.Button, onClick = onConfirm)
                                .semantics { contentDescription = "Done" },
                            contentAlignment = Alignment.Center,
                        ) {
                            LogItIcon(Res.drawable.ic_check_20, colors.textOnAccent, Modifier.size(20.dp))
                        }
                    } else {
                        Spacer(Modifier.size(44.dp, 1.dp))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
            if (footer != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = footer,
                )
            } else {
                Column(Modifier.navigationBarsPadding()) {}
            }
        }
    }
}
