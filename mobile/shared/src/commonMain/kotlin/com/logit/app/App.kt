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
import com.logit.app.navigation.NavTransitions
import com.logit.app.navigation.sheet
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
import com.logit.app.block.AdjustCopiedScreen
import com.logit.app.block.BlockEditorViewModel
import com.logit.app.block.BlockFormScreen
import com.logit.app.block.ClientDetailScreen
import com.logit.app.block.ClientDetailViewModel
import com.logit.app.block.ExerciseFilterSheet
import com.logit.app.block.ExercisePickerSheet
import com.logit.app.block.NewBlockSheet
import com.logit.app.block.WorkoutEditorScreen
import com.logit.app.coach.ClientsScreen
import com.logit.app.plan.ClientBlockScreen
import com.logit.app.plan.ClientBlockViewModel
import com.logit.app.plan.PlanHome
import com.logit.app.plan.PlanViewModel
import com.logit.app.plan.WorkoutPreviewScreen
import com.logit.app.plan.WorkoutPreviewViewModel
import com.logit.app.plan.WorkoutsTab
import com.logit.app.coach.NeedsAttention
import androidx.navigation.compose.navigation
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

        NavHost(
            nav,
            startDestination = start,
            enterTransition = NavTransitions.enter,
            exitTransition = NavTransitions.exit,
            popEnterTransition = NavTransitions.popEnter,
            popExitTransition = NavTransitions.popExit,
        ) {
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
                    val clientsState by clients.state.collectAsStateWithLifecycle()
                    val plan = viewModel { PlanViewModel(container.planApi) }
                    val clientMode = current.effectiveMode == AppMode.CLIENT && user.isCoach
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
                                onOpenClient = { nav.navigate(Route.ClientDetail(it)) },
                                onPlanOwn = { nav.navigate(Route.ClientDetail(user.id)) },
                            )
                        },
                        coachHome = {
                            NeedsAttention(clients, onCreatePlan = { nav.navigate(Route.NewBlock(it)) })
                            InviteRequests(clients, onResend = { nav.navigate(it.toResendRoute()) })
                        },
                        planHome = {
                            PlanHome(
                                plan,
                                clientMode,
                                onOpenBlock = { nav.navigate(Route.ClientBlock(it)) },
                                onOpenWorkout = { nav.navigate(Route.WorkoutPreview(it)) },
                            )
                        },
                        workoutsTab = { WorkoutsTab(plan, clientMode, onOpenBlock = { nav.navigate(Route.ClientBlock(it)) }) },
                        ownPlanSubtitle = clientsState.ownTraining?.plan?.currentBlock
                            ?.let { "Your own plan · Week ${it.currentWeek} of ${it.weeks}" } ?: "Your own plan",
                    )
                }
            }
            composable<Route.ClientBlock> { entry ->
                val blockId = entry.toRoute<Route.ClientBlock>().blockId
                ClientBlockScreen(
                    viewModel { ClientBlockViewModel(container.planApi, blockId) },
                    onBack = { nav.popBackStack() },
                    onOpenWorkout = { nav.navigate(Route.WorkoutPreview(it)) },
                )
            }
            composable<Route.WorkoutPreview> { entry ->
                val workoutId = entry.toRoute<Route.WorkoutPreview>().workoutId
                WorkoutPreviewScreen(viewModel { WorkoutPreviewViewModel(container.planApi, workoutId) }, onBack = { nav.popBackStack() })
            }
            composable<Route.ClientDetail> { entry ->
                val clientId = entry.toRoute<Route.ClientDetail>().clientId
                val detail = viewModel { ClientDetailViewModel(container.blockApi, clientId) }
                LaunchedEffect(Unit) { detail.refresh() }
                ClientDetailScreen(
                    detail,
                    onBack = { nav.popBackStack() },
                    onOpenBlock = { nav.navigate(Route.BlockFlow(clientId, blockId = it)) },
                    onNewBlock = { d ->
                        if (d.plan.latestBlock != null) nav.navigate(Route.NewBlock(clientId)) else nav.navigate(Route.BlockFlow(clientId))
                    },
                )
            }
            sheet<Route.NewBlock> { entry ->
                val clientId = entry.toRoute<Route.NewBlock>().clientId
                val detailVm = viewModel { ClientDetailViewModel(container.blockApi, clientId) }
                LaunchedEffect(Unit) { detailVm.refresh() }
                val detailState by detailVm.state.collectAsStateWithLifecycle()
                val d = detailState.detail
                if (d != null && d.plan.latestBlock == null) {
                    LaunchedEffect(Unit) { nav.navigate(Route.BlockFlow(clientId)) { popUpTo<Route.NewBlock> { inclusive = true } } }
                } else if (d != null) {
                    NewBlockSheet(
                        d,
                        onClose = { nav.popBackStack() },
                        onCopy = { nav.navigate(Route.BlockFlow(clientId, copy = true)) { popUpTo<Route.NewBlock> { inclusive = true } } },
                        onScratch = { nav.navigate(Route.BlockFlow(clientId)) { popUpTo<Route.NewBlock> { inclusive = true } } },
                    )
                } else if (detailState.failed) {
                    LaunchedEffect(Unit) { nav.popBackStack() }
                }
            }
            navigation<Route.BlockFlow>(startDestination = Route.BlockForm) {
                composable<Route.BlockForm> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@composable
                    BlockFormScreen(
                        editor,
                        onLeave = { nav.popBackStack<Route.BlockFlow>(inclusive = true) },
                        onOpenWorkout = { nav.navigate(Route.WorkoutEditor) },
                        onAdjust = { nav.navigate(Route.AdjustCopied) },
                    )
                }
                composable<Route.WorkoutEditor> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@composable
                    WorkoutEditorScreen(
                        editor,
                        onLeave = { nav.popBackStack() },
                        onAddExercise = { nav.navigate(Route.ExercisePicker) },
                        onReplace = { nav.navigate(Route.ExercisePicker) },
                    )
                }
                sheet<Route.ExercisePicker> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@sheet
                    ExercisePickerSheet(editor, onClose = { nav.popBackStack() }, onFilter = { nav.navigate(Route.ExerciseFilter) })
                }
                sheet<Route.ExerciseFilter> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@sheet
                    ExerciseFilterSheet(editor, onClose = { nav.popBackStack() })
                }
                composable<Route.AdjustCopied> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@composable
                    AdjustCopiedScreen(
                        editor,
                        onBack = { nav.popBackStack() },
                        onAddExercise = { nav.navigate(Route.ExercisePicker) },
                        onReplace = { nav.navigate(Route.ExercisePicker) },
                    )
                }
            }
            sheet<Route.InviteClient> {
                InviteClientSheet(
                    viewModel = viewModel { InviteClientViewModel(container.coachApi) },
                    onClose = { nav.popBackStack() },
                    onSent = { nav.navigate(it.toSentRoute(resent = false)) { popUpTo<Route.InviteClient> { inclusive = true } } },
                )
            }
            sheet<Route.ResendInvite> { entry ->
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
            sheet<Route.InviteSent> { entry ->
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

/** The block editor owned by the [Route.BlockFlow] graph entry, shared by the screens of the flow (004 research R10). */
@Composable
private fun NavHostController.blockEditor(entry: NavBackStackEntry, container: AppContainer): BlockEditorViewModel? {
    val parent = remember(entry) { runCatching { getBackStackEntry<Route.BlockFlow>() }.getOrNull() } ?: return null
    val route = parent.toRoute<Route.BlockFlow>()
    return viewModel(parent) { BlockEditorViewModel(container.blockApi, container.exerciseLibrary, route.clientId, route.blockId, route.copy) }
}

/** Destinations of a logged-in user; when the session ends there, the login screen is shown. */
private fun NavDestination.requiresSession(): Boolean =
    hasRoute<Route.Home>() || hasRoute<Route.AccountCreated>() || hasRoute<Route.InviteClient>() || hasRoute<Route.ResendInvite>() ||
        hasRoute<Route.InviteSent>() || hasRoute<Route.ClientDetail>() || hasRoute<Route.ClientBlock>() || hasRoute<Route.WorkoutPreview>() || hasRoute<Route.NewBlock>() || hasRoute<Route.BlockForm>() ||
        hasRoute<Route.WorkoutEditor>() || hasRoute<Route.ExercisePicker>() || hasRoute<Route.ExerciseFilter>() || hasRoute<Route.AdjustCopied>()

/** Replaces the whole back stack with [route]. */
private fun NavHostController.resetTo(route: Route) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

/** Back to a fresh login screen, optionally with the email prefilled (FR-023). */
private fun NavHostController.backToLogin(email: String?) = resetTo(Route.Login(email))
