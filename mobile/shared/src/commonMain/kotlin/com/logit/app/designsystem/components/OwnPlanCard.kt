package com.logit.app.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Hero card of client mode without a scheduled block (Figma 330:13151, UC09 4a): "Your own plan",
 * "No block scheduled" and the hint to create a block in coach mode.
 */
@Composable
fun OwnPlanCard(modifier: Modifier = Modifier) {
    PlanHeroCard("Your own plan", "No block scheduled", "Switch to Coaching to create a block for yourself.", modifier)
}
