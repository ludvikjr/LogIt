package com.logit.app.profile

import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.resources.ic_upload_20
import com.logit.app.designsystem.components.LogItDivider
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
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.ModeSwitchRow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.LoadError
import com.logit.app.plan.LoadingViewModel
import com.logit.app.resources.Res
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_clipboard_14
import com.logit.app.resources.ic_clipboard_20
import com.logit.app.resources.ic_logout_18
import com.logit.app.resources.ic_send_20

class ClientProfileViewModel(api: ProfileApi) : LoadingViewModel<ClientProfile>({ api.myProfile() })

class CoachProfileViewModel(api: ProfileApi) : LoadingViewModel<CoachProfile>({ api.coachProfile() })

/**
 * Client – Profile (Figma 129:9625, 391:17412, 421:16140; 009 FR-001 – FR-003, FR-006, FR-006a,
 * FR-012; 012 FR-001 – FR-003): the card with "Client since", "Your details", the coach and the current plan. The card with the name of the session,
 * "Privacy" and "Log out" never depend on the load, so the client can always log out (UC10 5a).
 */
@Composable
fun ClientProfileScreen(viewModel: ClientProfileViewModel, firstName: String, onOpenBlock: (String) -> Unit, onLogout: () -> Unit, onOpenPrivacy: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val profile = state.value
    ProfileLayout {
        ProfileCard(profile?.firstName ?: firstName, profileInitial(profile?.firstName ?: firstName), profile?.let { ProfileTexts.since("Client", it.clientSince) }, Res.drawable.ic_calendar_14, extraSpace = true)
        if (profile != null) {
            profile.details?.let { details ->
                ListSection("Your details", footnote = ClientDetailsTexts.ownNote(details.enteredAt)) {
                    ClientDetailsRows(details, ClientDetailsTexts.today(), withEmail = true)
                }
            }
            profile.coach?.let { coach ->
                ListSection("Coach") {
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(profileInitial(coach.firstName), colors.accentSecondary, colors.textOnAccent, textStyle = LogItTheme.typography.title2)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LogItText(coach.firstName, LogItTheme.typography.bodyStrong, colors.textPrimary)
                            LogItText("Your coach", LogItTheme.typography.caption, colors.textSecondary)
                        }
                    }
                }
            }
            ListSection("Training") {
                val block = profile.currentBlock
                ProfileRow(Res.drawable.ic_clipboard_20, "Current plan", block?.name ?: ProfileTexts.NO_PLAN, block?.let { { onOpenBlock(it.id) } })
            }
        } else if (state.failed) {
            LoadError(ProfileTexts.LOAD_FAILED, viewModel::refresh)
        } else {
            LoadingIndicator()
        }
        PrivacySection(onOpenPrivacy)
        LogItButton("Log out", onLogout, style = ButtonStyle.Destructive, icon = Res.drawable.ic_logout_18)
    }
}

/**
 * Coach – Profile (Figma 202:12513, 391:17498; 009 FR-004 – FR-010, FR-012): the card with "Coach
 * since" and the totals, "Mode" with the own training (UC09, only with own training), "Coaching"
 * with "Invite client" (UC01), "Export all results" (UC07 1a, 011 FR-011), "Privacy" (FR-006a) and
 * "Log out".
 */
@Composable
fun CoachProfileScreen(
    viewModel: CoachProfileViewModel,
    firstName: String,
    lastName: String,
    modeSubtitle: String?,
    onSwitchToClient: () -> Unit,
    onInvite: () -> Unit,
    onLogout: () -> Unit,
    onExportAll: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val profile = state.value
    ProfileLayout {
        val name = profile?.let { "${it.firstName} ${it.lastName}" } ?: "$firstName $lastName"
        ProfileCard(
            name, profileInitial(profile?.firstName ?: firstName), profile?.let { ProfileTexts.since("Coach", it.coachSince) }, Res.drawable.ic_clipboard_14,
            content = profile?.let { p -> { ProfileStats(listOf(p.clients to "Clients", p.blocksRunning to "Blocks running", p.reviewed to "Reviewed")) } },
        )
        if (profile != null) {
            modeSubtitle?.let { ListSection("Mode") { ModeSwitchRow("Switch to My training", it, onSwitchToClient) } }
            ListSection("Coaching") {
                ProfileRow(Res.drawable.ic_send_20, "Invite client", onClick = onInvite)
                LogItDivider()
                ProfileRow(Res.drawable.ic_upload_20, "Export all results", onClick = onExportAll, subtitle = "XLSX or CSV for every client")
            }
        } else if (state.failed) {
            LoadError(ProfileTexts.LOAD_FAILED, viewModel::refresh)
        } else {
            LoadingIndicator()
        }
        PrivacySection(onOpenPrivacy)
        LogItButton("Log out", onLogout, style = ButtonStyle.Secondary, icon = Res.drawable.ic_logout_18)
    }
}
