package com.logit.app.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import com.logit.app.core.session.AppMode
import com.logit.app.core.session.SessionManager
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItEasing
import com.logit.app.designsystem.components.LogItTabBar
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.TrainingModeBar
import com.logit.app.designsystem.components.initialsOf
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

/** Duration of the tab switch. */
private const val TAB_MS = 220

/**
 * Destination after login for both roles (FR-004): the role's tab bar with the Home header and
 * the Profile tab with logout. Coaches also get the Clients tab ([clientsTab], 002) and extra
 * home content below the header ([coachHome], invite requests and "Needs attention"). Clients get
 * their plan on Home ([planHome]) and the Workouts tab ([workoutsTab], 005). Both roles get the
 * Progress tab ([progressTab], 008).
 *
 * A coach with own training uses the same shell in client mode ([mode], 003 research R3): the
 * client tab bar, the training mode bar above every tab and the own plan on Home and in the
 * Workouts tab (005 FR-008). Coach-only
 * content is not composed there, so client mode loads no data of the coach's clients (003 FR-008).
 * Every switch opens the Home tab of the target mode.
 */
@Composable
fun RoleShell(
    user: CurrentUser,
    mode: AppMode,
    onSwitchMode: (AppMode) -> Unit,
    profileViewModel: ProfileViewModel,
    clientsTab: @Composable () -> Unit = {},
    coachHome: @Composable () -> Unit = {},
    planHome: @Composable () -> Unit = {},
    workoutsTab: @Composable () -> Unit = {},
    progressTab: @Composable () -> Unit = {},
    profileTab: @Composable () -> Unit = {},
) {
    val coachMode = user.isCoach && mode == AppMode.COACH
    val clientMode = user.isCoach && mode == AppMode.CLIENT
    var tab by rememberSaveable(mode) { mutableStateOf(Tab.Home) }
    Column(Modifier.fillMaxSize().background(LogItTheme.colors.bgCanvas).statusBarsPadding()) {
        if (clientMode) {
            TrainingModeBar(
                initials = initialsOf(user.firstName, ""), // the coach's own avatar shows the first initial (Figma 330:13136)
                onCoaching = { onSwitchMode(AppMode.COACH) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            )
        }
        // Switching tabs cross-fades the content with a short shift towards the chosen tab.
        AnimatedContent(
            tab,
            Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (fadeIn(tween(TAB_MS, delayMillis = TAB_MS / 4)) + slideInHorizontally(tween(TAB_MS + 60, easing = LogItEasing)) { direction * it / 14 })
                    .togetherWith(fadeOut(tween(TAB_MS / 2)) + slideOutHorizontally(tween(TAB_MS, easing = LogItEasing)) { -direction * it / 14 })
            },
            label = "tab",
        ) { shown ->
            Box(Modifier.fillMaxSize()) {
                when (shown) {
                    // A coach in own training switches back in the mode bar; their profile only logs out (003).
                    Tab.Profile -> if (clientMode) ProfileContent(onLogout = profileViewModel::logout) else profileTab()
                    Tab.Clients -> if (coachMode) clientsTab()
                    Tab.Workouts -> if (!coachMode) workoutsTab()
                    Tab.Progress -> progressTab()
                    else -> HomeContent(user.firstName) {
                        if (coachMode) coachHome() else planHome()
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
            val role = if (coachMode) TabRole.Coach else TabRole.Client
            val enabled = if (coachMode) setOf(Tab.Home, Tab.Clients, Tab.Progress, Tab.Profile) else setOf(Tab.Home, Tab.Workouts, Tab.Progress, Tab.Profile)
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

/** The profile of a coach in own training (003): the heading and "Log out" (Figma 129:9712). */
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
