package com.logit.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlin.reflect.KClass
import com.logit.app.designsystem.components.LocalSheetTransition
import com.logit.app.designsystem.components.LogItEasing
import com.logit.app.designsystem.components.SHEET_TRANSITION_MS
import com.logit.app.navigation.NavTransitions.isSheet

/**
 * Screen transitions. A pushed screen slides in from the end edge over the previous one, which
 * moves a quarter of the way out; going back reverses it. Sheets ([sheet]) fade in their backdrop
 * while the panel slides up, and the screen below stays in place.
 *
 * The curve starts fast and settles softly like the iOS navigation push, so the screen moves from
 * the first frame instead of accelerating out of a standstill.
 */
object NavTransitions {
    private const val PUSH_MS = 380
    private fun <T> push() = tween<T>(PUSH_MS, easing = LogItEasing)

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideInHorizontally(push()) { it }
    }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (targetState.isSheet()) ExitTransition.KeepUntilTransitionsFinished else slideOutHorizontally(push()) { -it / 4 }
    }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (initialState.isSheet()) EnterTransition.None else slideInHorizontally(push()) { -it / 4 }
    }
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutHorizontally(push()) { it }
    }

    /** Routes registered by [sheet] while the graph is built. */
    @PublishedApi
    internal val sheetRoutes = mutableSetOf<KClass<*>>()

    fun NavBackStackEntry.isSheet(): Boolean = sheetRoutes.any { destination.hasRoute(it) }
}

/**
 * A destination shown as a sheet (`LogItSheet`): the backdrop fades and the panel slides up and
 * back down. A sheet opened from another sheet keeps the backdrop and swaps the panels. The route is
 * registered in [NavTransitions.isSheet] so that the screen below stays in place.
 */
inline fun <reified T : Any> NavGraphBuilder.sheet(noinline content: @Composable (NavBackStackEntry) -> Unit) {
    NavTransitions.sheetRoutes += T::class
    composable<T>(
        enterTransition = { fadeIn(tween(SHEET_TRANSITION_MS)) },
        exitTransition = { if (targetState.isSheet()) ExitTransition.KeepUntilTransitionsFinished else fadeOut(tween(SHEET_TRANSITION_MS)) },
        popEnterTransition = { if (initialState.isSheet()) EnterTransition.None else fadeIn(tween(SHEET_TRANSITION_MS)) },
        popExitTransition = { fadeOut(tween(SHEET_TRANSITION_MS)) },
    ) { entry ->
        CompositionLocalProvider(LocalSheetTransition provides this) { content(entry) }
    }
}
