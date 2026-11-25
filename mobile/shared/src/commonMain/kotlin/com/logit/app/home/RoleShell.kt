package com.logit.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.CurrentUser
import com.logit.app.core.session.SessionManager
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItTabBar
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.components.Tab
import com.logit.app.designsystem.components.TabRole
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_logout_18
import kotlinx.coroutines.launch
import com.logit.app.core.format.Dates
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Logout from the profile (US4, UC10 5a, FR-024). */
class ProfileViewModel(private val sessions: SessionManager) : ViewModel() {
    fun logout() {
        viewModelScope.launch { sessions.logout() }
    }
}

/**
 * Destination after login for both roles (FR-004): the role's tab bar with the Home header and
 * the Profile tab with logout. Coaches also get the Clients tab ([clientsTab], 002) and extra
 * home content below the header ([coachHome], invite requests). The content of the other tabs
 * belongs to UC03, UC05 and UC06; until they exist, their tabs are shown but inactive.
 */
@Composable
fun RoleShell(
    user: CurrentUser,
    profileViewModel: ProfileViewModel,
    clientsTab: @Composable () -> Unit = {},
    coachHome: @Composable () -> Unit = {},
) {
    val role = if (user.isCoach) TabRole.Coach else TabRole.Client
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    Column(Modifier.fillMaxSize().background(LogItTheme.colors.bgCanvas).statusBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                Tab.Profile -> ProfileContent(onLogout = profileViewModel::logout)
                Tab.Clients -> clientsTab()
                else -> HomeContent(user.firstName) { if (user.isCoach) coachHome() }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
            val enabled = if (user.isCoach) setOf(Tab.Home, Tab.Clients, Tab.Profile) else setOf(Tab.Home, Tab.Profile)
            LogItTabBar(role = role, active = tab, onSelect = { tab = it }, enabledTabs = enabled)
        }
    }
}

/** Home header, Figma 148:10667 (coach) / 128:9301 (client). */
@Composable
private fun HomeContent(firstName: String, extra: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LogItText(todayLabel().uppercase(), LogItTheme.typography.overline, LogItTheme.colors.accentPrimary)
            LogItText("Welcome back,\n$firstName!", LogItTheme.typography.displayL, LogItTheme.colors.textPrimary)
        }
        extra()
    }
}

/** Profile header (Figma 129:9631) and the "Log out" button (Figma 129:9712, Destructive). */
@Composable
private fun ProfileContent(onLogout: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeading(overline = "Account", title = "Profile", modifier = Modifier.padding(top = 4.dp))
        LogItButton("Log out", onLogout, style = ButtonStyle.Destructive, icon = Res.drawable.ic_logout_18)
    }
}

private val weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/** "Wednesday, Nov 18" as in Figma. */
private fun todayLabel(): String {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    return "${weekdays[today.dayOfWeek.ordinal]}, ${Dates.MONTHS[today.month.ordinal]} ${today.day}"
}
