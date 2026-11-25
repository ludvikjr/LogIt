package com.logit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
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
import com.logit.app.auth.signup.OwnTrainingViewModel
import com.logit.app.auth.signup.SignupScreen
import com.logit.app.auth.signup.SignupViewModel
import com.logit.app.coach.ClientsScreen
import com.logit.app.core.session.AppMode
import com.logit.app.coach.CoachMessages
import com.logit.app.coach.InviteRequests
import com.logit.app.coach.ClientsViewModel
import com.logit.app.coach.InviteClientSheet
import com.logit.app.coach.InviteClientViewModel
import com.logit.app.coach.InviteRequest
import com.logit.app.coach.InviteSentScreen
import com.logit.app.coach.InviteStatus
import com.logit.app.coach.InvitedClient
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.invite.AccountActivatedScreen
import com.logit.app.invite.ActivationViewModel
import com.logit.app.invite.InviteDetailsScreen
import com.logit.app.invite.InviteEntryScreen
import com.logit.app.invite.InviteLinkGate
import com.logit.app.invite.InvitePasswordScreen
import com.logit.app.invite.LinkState
import com.logit.app.invite.LogoutForInviteDialog
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation.NavBackStackEntry
import kotlinx.coroutines.launch
import com.logit.app.home.ProfileViewModel
import com.logit.app.home.RoleShell
import com.logit.app.navigation.DeepLinks
import com.logit.app.navigation.PendingLink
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
            if (session == null && nav.currentBackStackEntry?.destination?.requiresSession() == true) {
                nav.resetTo(Route.Login())
            }
        }
        val inviteGate = remember { InviteLinkGate() }
        val invitePrompt by inviteGate.prompt.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        val uriHandler = LocalUriHandler.current
        if (invitePrompt != null) {
            LogoutForInviteDialog(
                onConfirm = {
                    inviteGate.confirm()?.let { token ->
                        nav.resetTo(Route.Invite(token))
                        scope.launch { container.sessions.logout() }
                    }
                },
                onDismiss = inviteGate::cancel,
            )
        }
        val pendingLink by DeepLinks.pending.collectAsStateWithLifecycle()
        LaunchedEffect(pendingLink) {
            when (val link = pendingLink) {
                is PendingLink.ResetPassword -> {
                    DeepLinks.consume()
                    nav.navigate(Route.SetNewPassword(link.token))
                }
                is PendingLink.Invite -> {
                    DeepLinks.consume()
                    inviteGate.open(link.token, container.sessions.session.value != null)?.let { nav.navigate(Route.Invite(it)) }
                }
                null -> Unit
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
                AccountCreatedScreen(
                    entry.toRoute<Route.AccountCreated>().firstName,
                    ownTraining = viewModel { OwnTrainingViewModel(container.coachApi, container.sessions) },
                    onContinue = { nav.resetTo(Route.Home) },
                    onInviteClient = {
                        nav.resetTo(Route.Home)
                        nav.navigate(Route.InviteClient)
                    },
                    onOwnTrainingStarted = { nav.resetTo(Route.Home) },
                )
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
                val current = session
                if (current != null) {
                    val user = current.user
                    val clients = viewModel { ClientsViewModel(container.coachApi) }
                    RoleShell(
                        user,
                        mode = current.effectiveMode,
                        onSwitchMode = container.sessions::setMode,
                        profileViewModel = viewModel { ProfileViewModel(container.sessions) },
                        clientsTab = {
                            ClientsScreen(
                                clients,
                                onInvite = { nav.navigate(Route.InviteClient) },
                                onResend = { nav.navigate(it.toResendRoute()) },
                                self = user.takeIf { it.ownTrainingEnabled },
                                onOpenOwnTraining = { container.sessions.setMode(AppMode.CLIENT) },
                            )
                        },
                        coachHome = { InviteRequests(clients, onResend = { nav.navigate(it.toResendRoute()) }) },
                    )
                }
            }
            composable<Route.InviteClient> {
                InviteClientSheet(
                    viewModel = viewModel { InviteClientViewModel(container.coachApi) },
                    onClose = { nav.popBackStack() },
                    onSent = { nav.navigate(it.toSentRoute(resent = false)) { popUpTo<Route.InviteClient> { inclusive = true } } },
                )
            }
            composable<Route.ResendInvite> { entry ->
                val route = entry.toRoute<Route.ResendInvite>()
                InviteClientSheet(
                    viewModel = viewModel {
                        InviteClientViewModel(container.coachApi, route.clientId, InviteRequest(route.firstName, route.lastName, route.email))
                    },
                    onClose = { nav.popBackStack() },
                    onSent = {
                        nav.navigate(it.toSentRoute(resent = true, requestCleared = route.requested)) {
                            popUpTo<Route.ResendInvite> { inclusive = true }
                        }
                    },
                    resendIntro = CoachMessages.resendIntro(route.firstName, route.expiredAt, route.requested),
                )
            }
            composable<Route.Invite> { entry ->
                val token = entry.toRoute<Route.Invite>().token
                val activation = viewModel { ActivationViewModel(token, container.inviteApi, container.authApi, container.sessions) }
                InviteEntryScreen(
                    activation,
                    onAccept = { nav.navigate(Route.InvitePassword) },
                    onLogIn = { nav.backToLogin(null) },
                    onOpenTerms = { activation.termsUrl?.let(uriHandler::openUri) },
                    onOpenPrivacy = { activation.privacyUrl?.let(uriHandler::openUri) },
                )
            }
            composable<Route.InvitePassword> { entry ->
                val activation = nav.activationViewModel(entry, container) ?: return@composable
                InvitePasswordScreen(activation, onBack = { nav.popBackStack() }, onContinue = { nav.navigate(Route.InviteDetails) })
            }
            composable<Route.InviteDetails> { entry ->
                val activation = nav.activationViewModel(entry, container) ?: return@composable
                val state by activation.state.collectAsStateWithLifecycle()
                LaunchedEffect(state.link) {
                    // The link stopped working while the client filled in the steps (FR-017).
                    if (state.link != null && state.link != LinkState.VALID) nav.popBackStack<Route.Invite>(inclusive = false)
                }
                InviteDetailsScreen(
                    activation,
                    onBack = { nav.popBackStack() },
                    onActivated = { nav.resetTo(Route.InviteActivated(state.firstName, state.coachFirstName)) },
                    onPasswordRejected = { nav.popBackStack() },
                )
            }
            composable<Route.InviteActivated> { entry ->
                val route = entry.toRoute<Route.InviteActivated>()
                AccountActivatedScreen(route.firstName, route.coachFirstName, onGoHome = { nav.resetTo(Route.Home) })
            }
            composable<Route.InviteSent> { entry ->
                val route = entry.toRoute<Route.InviteSent>()
                InviteSentScreen(
                    InvitedClient("", route.firstName, route.lastName, route.email, "", route.expiresAt, InviteStatus.PENDING),
                    resent = route.resent,
                    onDone = { nav.popBackStack() },
                    requestCleared = route.requestCleared,
                )
            }
        }
    }
}

private fun InvitedClient.toSentRoute(resent: Boolean, requestCleared: Boolean = false) =
    Route.InviteSent(firstName, lastName, email, expiresAt, resent, requestCleared)

private fun InvitedClient.toResendRoute() =
    Route.ResendInvite(clientId, firstName, lastName, email, expiresAt, status == InviteStatus.NEW_INVITE_REQUESTED)

/** The activation view model owned by the [Route.Invite] entry, shared by the following steps. */
@Composable
private fun NavHostController.activationViewModel(entry: NavBackStackEntry, container: AppContainer): ActivationViewModel? {
    val parent = remember(entry) { runCatching { getBackStackEntry<Route.Invite>() }.getOrNull() } ?: return null
    val token = parent.toRoute<Route.Invite>().token
    return viewModel(parent) { ActivationViewModel(token, container.inviteApi, container.authApi, container.sessions) }
}

/** Destinations of a logged-in user; when the session ends there, the login screen is shown. */
private fun NavDestination.requiresSession(): Boolean =
    hasRoute<Route.Home>() || hasRoute<Route.AccountCreated>() || hasRoute<Route.InviteClient>() || hasRoute<Route.ResendInvite>() || hasRoute<Route.InviteSent>()

/** Replaces the whole back stack with [route]. */
private fun NavHostController.resetTo(route: Route) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

/** Back to a fresh login screen, optionally with the email prefilled (FR-023). */
private fun NavHostController.backToLogin(email: String?) = resetTo(Route.Login(email))
