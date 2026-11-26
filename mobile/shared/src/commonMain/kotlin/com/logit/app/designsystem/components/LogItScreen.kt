package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme

/**
 * Screen layout used by the Figma frames: canvas background, scrollable content (16 dp sides,
 * 8 dp top, 24 dp bottom) and an optional footer pinned above the keyboard and home indicator.
 * With [hideFooterWithKeyboard] the footer is hidden while the keyboard is open, so a tap meant for
 * a field cannot hit it (the workout detail, where fields sit right above "Finish workout").
 */
@Composable
fun LogItScreen(
    modifier: Modifier = Modifier,
    spacing: Dp = 18.dp,
    centerContent: Boolean = false,
    contentTopPadding: Dp = 8.dp,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    hideFooterWithKeyboard: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(LogItTheme.colors.bgCanvas)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = contentTopPadding, bottom = 24.dp),
            verticalArrangement = if (centerContent) {
                Arrangement.spacedBy(spacing, Alignment.CenterVertically)
            } else {
                Arrangement.spacedBy(spacing)
            },
            horizontalAlignment = if (centerContent) Alignment.CenterHorizontally else Alignment.Start,
            content = content,
        )
        if (footer != null && !(hideFooterWithKeyboard && WindowInsets.ime.getBottom(LocalDensity.current) > 0)) {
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
