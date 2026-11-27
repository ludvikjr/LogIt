package com.logit.app.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.navigation.Route
import com.logit.app.resources.Res
import com.logit.app.resources.ic_trending_up_14

/** What the progress sheet needs from an entry point (008 FR-008). */
data class ProgressTarget(
    val exerciseId: String,
    val label: String,
    val prescription: String,
    val plannedExerciseId: String? = null,
    val clientId: String? = null,
) {
    fun route() = Route.ExerciseProgress(exerciseId, label, prescription, clientId, plannedExerciseId)
}

/** The trend icon of an exercise opening its progress (Figma `icon/trendingUp`, 008 FR-008). */
@Composable
fun TrendButton(exerciseName: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Box(
        Modifier.size(28.dp).clip(CircleShape).background(colors.accentPrimarySoft)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = "Progress of $exerciseName" },
        contentAlignment = Alignment.Center,
    ) {
        LogItIcon(Res.drawable.ic_trending_up_14, colors.accentPrimary, Modifier.size(14.dp))
    }
}
