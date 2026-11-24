package com.logit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.logit.app.auth.login.LoginScreen
import com.logit.app.auth.login.LoginViewModel
import com.logit.app.auth.reset.ForgotPasswordScreen
import com.logit.app.auth.reset.ForgotPasswordViewModel
import com.logit.app.auth.reset.ResendLinkViewModel
import com.logit.app.auth.reset.ResetLinkExpiredScreen
import com.logit.app.auth.reset.ResetLinkSentScreen
import com.logit.app.auth.reset.SetNewPasswordScreen
import com.logit.app.auth.reset.SetNewPasswordViewModel
import com.logit.app.auth.signup.AccountCreatedScreen
import com.logit.app.auth.signup.SignupScreen
import com.logit.app.auth.signup.SignupViewModel
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.home.ProfileViewModel
import com.logit.app.home.RoleShell
import com.logit.app.navigation.DeepLinks
import com.logit.app.navigation.Route

/**
 * Root of the app: theme, navigation and session routing (research R11). A stored session opens
 * the role's home immediately and is validated in the background; whenever the session ends
 * (logout, expiry, revoked), the login screen is shown.
 */
@Composable
fun App(container: AppContainer) {
    LogItTheme {
        val nav = rememberNavController()
        val session by container.sessions.session.collectAsStateWithLifecycle()
        val start: Route = remember { if (container.sessions.session.value != null) Route.Home else Route.Login() }

        LaunchedEffect(Unit) { container.sessions.validate() }
        LaunchedEffect(session == null) {
            if (session == null && nav.currentBackStackEntry?.destination?.hasRoute<Route.Home>() == true) {
                nav.resetTo(Route.Login())
            }
        }
        val resetToken by DeepLinks.resetToken.collectAsStateWithLifecycle()
        LaunchedEffect(resetToken) {
            resetToken?.let {
                DeepLinks.consume()
                nav.navigate(Route.SetNewPassword(it))
            }
        }

        NavHost(nav, startDestination = start) {
            composable<Route.Login> { entry ->
                val route = entry.toRoute<Route.Login>()
                LoginScreen(
                    viewModel = viewModel { LoginViewModel(container.authApi, container.sessions, route.email) },
                    onLoggedIn = { nav.resetTo(Route.Home) },
                    onCreateCoachAccount = { nav.navigate(Route.Signup) },
                    onForgotPassword = { email -> nav.navigate(Route.ForgotPassword(email.ifBlank { null })) },
                )
            }
            composable<Route.Signup> {
                SignupScreen(
                    viewModel = viewModel { SignupViewModel(container.authApi, container.sessions) },
                    onBack = { nav.popBackStack() },
                    onLogIn = { nav.popBackStack() },
                    onCreated = { firstName -> nav.resetTo(Route.AccountCreated(firstName)) },
                )
            }
            composable<Route.AccountCreated> { entry ->
                AccountCreatedScreen(entry.toRoute<Route.AccountCreated>().firstName, onContinue = { nav.resetTo(Route.Home) })
            }
            composable<Route.ForgotPassword> { entry ->
                val route = entry.toRoute<Route.ForgotPassword>()
                ForgotPasswordScreen(
                    viewModel = viewModel { ForgotPasswordViewModel(container.authApi, route.email) },
                    onBack = { nav.popBackStack() },
                    onSent = { email -> nav.navigate(Route.ResetLinkSent(email)) { popUpTo<Route.ForgotPassword> { inclusive = true } } },
                )
            }
            composable<Route.ResetLinkSent> { entry ->
                ResetLinkSentScreen(entry.toRoute<Route.ResetLinkSent>().email, onBackToLogin = { nav.backToLogin(null) })
            }
            composable<Route.SetNewPassword> { entry ->
                val token = entry.toRoute<Route.SetNewPassword>().token
                SetNewPasswordScreen(
                    viewModel = viewModel { SetNewPasswordViewModel(container.authApi, token) },
                    onBack = { nav.backToLogin(null) },
                    onLinkInvalid = { nav.navigate(Route.ResetLinkExpired(token)) { popUpTo<Route.SetNewPassword> { inclusive = true } } },
                    onCompleted = { email -> nav.backToLogin(email) },
                )
            }
            composable<Route.ResetLinkExpired> { entry ->
                val token = entry.toRoute<Route.ResetLinkExpired>().token
                ResetLinkExpiredScreen(
                    viewModel = viewModel { ResendLinkViewModel(container.authApi, token) },
                    onSent = { nav.navigate(Route.ResetLinkSent(null)) { popUpTo<Route.ResetLinkExpired> { inclusive = true } } },
                )
            }
            composable<Route.Home> {
                val user = session?.user
                if (user != null) {
                    RoleShell(user, viewModel { ProfileViewModel(container.sessions) })
                }
            }
        }
    }
}

/** Replaces the whole back stack with [route]. */
private fun NavHostController.resetTo(route: Route) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

/** Back to a fresh login screen, optionally with the email prefilled (FR-023). */
private fun NavHostController.backToLogin(email: String?) = resetTo(Route.Login(email))
