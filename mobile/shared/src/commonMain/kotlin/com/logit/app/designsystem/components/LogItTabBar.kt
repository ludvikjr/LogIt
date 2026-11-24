package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_chart_22
import com.logit.app.resources.ic_dumbbell_22
import com.logit.app.resources.ic_home_22
import com.logit.app.resources.ic_user_22
import com.logit.app.resources.ic_users_22
import org.jetbrains.compose.resources.DrawableResource

enum class TabRole { Client, Coach }

enum class Tab(val label: String, val icon: DrawableResource) {
    Home("Home", Res.drawable.ic_home_22),
    Workouts("Workouts", Res.drawable.ic_dumbbell_22),
    Clients("Clients", Res.drawable.ic_users_22),
    Progress("Progress", Res.drawable.ic_chart_22),
    Profile("Profile", Res.drawable.ic_user_22),
    ;

    companion object {
        fun forRole(role: TabRole): List<Tab> = when (role) {
            TabRole.Client -> listOf(Home, Workouts, Progress, Profile)
            TabRole.Coach -> listOf(Home, Clients, Progress, Profile)
        }
    }
}

/**
 * Floating tab bar (Figma `Tab bar` 126:9599, variants Role × Active). [enabledTabs] limits which
 * tabs react to taps; tabs of features that are not built yet are shown but inactive.
 */
@Composable
fun LogItTabBar(role: TabRole, active: Tab, onSelect: (Tab) -> Unit, enabledTabs: Set<Tab>) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(34.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .floatShadow(shape)
            .clip(shape)
            .background(colors.bgSurface)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.forRole(role).forEach { tab ->
            val selected = tab == active
            val itemShape = RoundedCornerShape(26.dp)
            Row(
                modifier = Modifier
                    .clip(itemShape)
                    .then(if (selected) Modifier.border(1.5.dp, colors.accentPrimary, itemShape) else Modifier)
                    .clickable(enabled = tab in enabledTabs && !selected, role = Role.Tab) { onSelect(tab) }
                    .semantics { contentDescription = tab.label }
                    .padding(horizontal = if (selected) 18.dp else 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogItIcon(tab.icon, if (selected) colors.accentPrimary else colors.textTertiary, Modifier.size(22.dp))
                if (selected) LogItText(tab.label, LogItTheme.typography.captionStrong, colors.accentPrimary)
            }
        }
    }
}
