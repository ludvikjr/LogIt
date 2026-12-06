package com.logit.app.block

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.LoadError
import com.logit.app.profile.ClientDetailsRows
import com.logit.app.profile.ClientDetailsTexts

/**
 * Coach – Client details sheet (Figma 421:16524; 012 FR-006): the client's avatar, full name and
 * email, the rows "Date of birth", "Height", "Weight", "Phone" and the note when they were entered.
 * Loads the client detail on its own (research R4), so it does not depend on the screen that opened
 * it; the loading indicator and the load error with "Try again" while it cannot.
 */
@Composable
fun ClientDetailsSheet(viewModel: ClientDetailViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    LogItSheet(title = "Client details", onClose = onClose) {
        val detail = state.detail
        val details = detail?.details
        when {
            detail != null && details != null -> {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(initialsOf(detail.firstName, ""), colors.accentPrimary, colors.textOnAccent)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText("${detail.firstName} ${detail.lastName}", LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText(details.email, LogItTheme.typography.caption, colors.textSecondary)
                    }
                }
                LogItCard { ClientDetailsRows(details, ClientDetailsTexts.today(), withEmail = false) }
                LogItText(ClientDetailsTexts.coachNote(detail.firstName, details.enteredAt), LogItTheme.typography.caption, colors.textTertiary)
            }
            state.failed -> LoadError(ClientDetailsTexts.LOAD_FAILED, viewModel::refresh)
            else -> LoadingIndicator()
        }
    }
}
