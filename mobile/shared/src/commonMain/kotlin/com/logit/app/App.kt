package com.logit.app

import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LoadingGate
import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.resources.Res
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import com.logit.app.resources.ic_alert_18
import com.logit.app.designsystem.components.BannerTone
import com.logit.app.designsystem.components.InfoBanner
import androidx.compose.ui.window.Popup
import com.logit.app.video.VideoLinks
import com.logit.app.export.ExportViewModel
import com.logit.app.export.ExportSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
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
import com.logit.app.block.AdjustCopiedScreen
import com.logit.app.block.BlockEditorViewModel
import com.logit.app.block.BlockFormScreen
import com.logit.app.block.BlockTexts
import com.logit.app.block.ClientDetailScreen
import com.logit.app.block.ClientDetailsSheet
import com.logit.app.block.ClientDetailViewModel
import com.logit.app.block.DraftExercise
import com.logit.app.block.ExerciseFilterSheet
import com.logit.app.block.ExercisePickerSheet
import com.logit.app.block.NewBlockSheet
import com.logit.app.block.WorkoutEditorScreen
import com.logit.app.coach.CoachHomeHero
import com.logit.app.coach.ClientsScreen
import com.logit.app.coach.ClientsViewModel
import com.logit.app.coach.CoachMessages
import com.logit.app.coach.InviteClientSheet
import com.logit.app.coach.InviteClientViewModel
import com.logit.app.coach.InviteRequest
import com.logit.app.coach.InviteRequests
import com.logit.app.coach.InviteSentScreen
import com.logit.app.coach.InviteStatus
import com.logit.app.coach.InvitedClient
import com.logit.app.coach.NeedsAttention
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.AppMode
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.feedback.CoachFeedbackScreen
import com.logit.app.feedback.CoachFeedbackViewModel
import com.logit.app.feedback.FeedbackInboxScreen
import com.logit.app.feedback.FeedbackInboxViewModel
import com.logit.app.feedback.ReviewCard
import com.logit.app.feedback.ReviewCardViewModel
import com.logit.app.feedback.WorkoutReviewScreen
import com.logit.app.feedback.WorkoutReviewViewModel
import com.logit.app.home.ProfileViewModel
import com.logit.app.home.RoleShell
import com.logit.app.invite.AccountActivatedScreen
import com.logit.app.invite.ActivationViewModel
import com.logit.app.invite.InviteDetailsScreen
import com.logit.app.invite.InviteEntryScreen
import com.logit.app.invite.InviteLinkGate
import com.logit.app.invite.InvitePasswordScreen
import com.logit.app.invite.LinkState
import com.logit.app.invite.LogoutForInviteDialog
import com.logit.app.log.ActiveWorkout
import com.logit.app.log.CheckInSheet
import com.logit.app.log.FeedbackSheet
import com.logit.app.log.LogFilterSheet
import com.logit.app.log.ExerciseResultsSheet
import com.logit.app.log.LogSummaryViewModel
import com.logit.app.log.LogTexts
import com.logit.app.log.LoggingFor
import com.logit.app.log.PickerPurpose
import com.logit.app.log.RequestChangeSheet
import com.logit.app.log.SwapSheet
import com.logit.app.log.VideoSetSheet
import com.logit.app.log.WorkoutLogScreen
import com.logit.app.log.WorkoutLogViewModel
import com.logit.app.log.WorkoutSummaryRules
import com.logit.app.log.WorkoutSummaryScreen
import com.logit.app.log.toActiveWorkout
import com.logit.app.log.toPrescription
import com.logit.app.navigation.DeepLinks
import com.logit.app.navigation.NavTransitions
import com.logit.app.navigation.PendingLink
import com.logit.app.navigation.Route
import com.logit.app.navigation.sheet
import com.logit.app.plan.ActivityViewModel
import com.logit.app.plan.ClientBlockScreen
import com.logit.app.plan.ClientBlockViewModel
import com.logit.app.plan.LoadError
import com.logit.app.plan.PlanHome
import com.logit.app.plan.PlanViewModel
import com.logit.app.plan.WorkoutPreviewScreen
import com.logit.app.plan.WorkoutPreviewViewModel
import com.logit.app.plan.WorkoutsTab
import com.logit.app.profile.ClientProfileScreen
import com.logit.app.profile.ClientProfileViewModel
import com.logit.app.profile.CoachProfileScreen
import com.logit.app.profile.CoachProfileViewModel
import com.logit.app.progress.ActivityFeedViewModel
import com.logit.app.progress.AllActivityScreen
import com.logit.app.progress.BlockHistoryViewModel
import com.logit.app.progress.ClientProgressViewModel
import com.logit.app.progress.CoachProgressScreen
import com.logit.app.progress.CoachProgressViewModel
import com.logit.app.progress.ExerciseProgressSheet
import com.logit.app.progress.ExerciseProgressViewModel
import com.logit.app.progress.ProgressScreen
import com.logit.app.progress.ProgressTarget
import com.logit.app.progress.RecentActivityCard
import com.logit.app.video.VideoReviewScreen
import com.logit.app.video.VideoReviewViewModel
import com.logit.app.video.WatchVideoScreen
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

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
        var linkMessage by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(pendingLink, session != null) {
            when (val link = pendingLink) {
                is PendingLink.ResetPassword -> {
                    DeepLinks.consume()
                    nav.navigate(Route.SetNewPassword(link.token))
                }
                is PendingLink.Invite -> {
                    DeepLinks.consume()
                    inviteGate.open(link.token, container.sessions.session.value != null)?.let { nav.navigate(Route.Invite(it)) }
                }
                // 011 contracts/deep-links.md: a video link waits for the login, then opens the video.
                // Resolved outside the effect: consuming the link restarts it, which would cancel the call.
                is PendingLink.Video -> if (container.sessions.session.value != null) {
                    DeepLinks.consume()
                    scope.launch {
                        when (val outcome = VideoLinks.outcome(link.videoId, container.videoApi.link(link.videoId))) {
                            is VideoLinks.Outcome.Open -> {
                                container.sessions.setMode(outcome.mode)
                                nav.navigate(outcome.route)
                            }
                            is VideoLinks.Outcome.Message -> linkMessage = outcome.text
                        }
                    }
                }
                null -> Unit
            }
        }
        linkMessage?.let { text ->
            Popup(alignment = Alignment.TopCenter, onDismissRequest = { linkMessage = null }) {
                InfoBanner(
                    text,
                    Res.drawable.ic_alert_18,
                    Modifier.statusBarsPadding().padding(16.dp).clickable { linkMessage = null },
                    tone = BannerTone.DANGER,
                )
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
                    val activity = viewModel { ActivityViewModel(container.logApi) }
                    // A workout in progress is opened directly after the app starts (006 FR-017).
                    LaunchedEffect(user.id) {
                        if (!container.resumeChecked) {
                            container.resumeChecked = true
                            if (container.activeWorkouts.load(user.id) != null) nav.navigate(Route.LogFlow)
                        }
                    }
                    val clientMode = current.effectiveMode == AppMode.CLIENT && user.isCoach
                    val profileViewModel = viewModel { ProfileViewModel(container.sessions) }
                    RoleShell(
                        user,
                        mode = current.effectiveMode,
                        onSwitchMode = container.sessions::setMode,
                        profileViewModel = profileViewModel,
                        clientsTab = {
                            ClientsScreen(
                                clients,
                                onInvite = { nav.navigate(Route.InviteClient) },
                                onResend = { nav.navigate(it.toResendRoute()) },
                                self = user.takeIf { it.ownTrainingEnabled },
                                onOpenClient = { nav.navigate(Route.ClientDetail(it)) },
                                onOpenOwn = { nav.navigate(Route.ClientDetail(user.id)) },
                            )
                        },
                        coachHome = {
                            val review = viewModel { ReviewCardViewModel(container.feedbackApi) }
                            val feed = viewModel(key = "activity-home") { ActivityFeedViewModel(container.progressApi, HOME_ACTIVITY) }
                            val reviewLoading = review.state.collectAsStateWithLifecycle().value.loading
                            val feedLoading = feed.state.collectAsStateWithLifecycle().value.loading
                            // The sections load on their own and appear together once all of them are loaded.
                            LoadingGate(ready = !clientsState.loading && !reviewLoading && !feedLoading) {
                                // 009 FR-013 – FR-014b: the hero above the clients that need attention.
                                CoachHomeHero(clients, onInvite = { nav.navigate(Route.InviteClient) })
                                NeedsAttention(clients, onCreatePlan = { nav.navigate(Route.NewBlock(it)) })
                                InviteRequests(clients, onResend = { nav.navigate(it.toResendRoute()) })
                                // 007 FR-027: below "Needs attention" (Figma 148:10660).
                                ReviewCard(review, onOpenInbox = { nav.navigate(Route.FeedbackInbox) })
                                // 008 FR-021: recent activity below the review card (Figma 148:10660).
                                RecentActivityCard(
                                    feed,
                                    onOpenAll = { nav.navigate(Route.Activity) },
                                    onOpenItem = { nav.navigate(if (it.hasReview) Route.WorkoutReview(it.logId) else Route.LogSummary(it.logId, coach = true)) },
                                )
                            }
                        },
                        planHome = {
                            PlanHome(
                                plan,
                                clientMode,
                                onOpenBlock = { nav.navigate(Route.ClientBlock(it)) },
                                onOpenWorkout = { nav.navigate(Route.WorkoutPreview(it)) },
                                activity = activity,
                                onOpenLog = { nav.navigate(Route.LogSummary(it)) },
                                onOpenFeedback = { nav.navigate(Route.CoachFeedback(it)) },
                            )
                        },
                        workoutsTab = { WorkoutsTab(plan, clientMode, onOpenBlock = { nav.navigate(Route.ClientBlock(it)) }) },
                        progressTab = {
                            if (current.effectiveMode == AppMode.COACH && user.isCoach) {
                                CoachProgressScreen(
                                    viewModel { CoachProgressViewModel(container.progressApi) },
                                    onOpenClient = { nav.navigate(Route.ClientDetail(it)) },
                                    onExport = { nav.navigate(Route.Export()) },
                                )
                            } else {
                                ProgressScreen(viewModel { ClientProgressViewModel(container.progressApi) }, onOpenBlock = { nav.navigate(Route.ClientBlock(it)) })
                            }
                        },
                        profileTab = {
                            // 009: the profile of the coach and of the client (Figma 202:12513, 421:16140).
                            if (current.effectiveMode == AppMode.COACH && user.isCoach) {
                                CoachProfileScreen(
                                    viewModel { CoachProfileViewModel(container.profileApi) },
                                    firstName = user.firstName,
                                    lastName = user.lastName,
                                    modeSubtitle = if (user.ownTrainingEnabled) {
                                        clientsState.ownTraining?.plan?.currentBlock
                                            ?.let { "Your own plan · Week ${it.currentWeek} of ${it.weeks}" } ?: "Your own plan"
                                    } else {
                                        null
                                    },
                                    onSwitchToClient = { container.sessions.setMode(AppMode.CLIENT) },
                                    onInvite = { nav.navigate(Route.InviteClient) },
                                    onLogout = profileViewModel::logout,
                                    onExportAll = { nav.navigate(Route.Export()) },
                                    onOpenPrivacy = { uriHandler.openUri(container.privacyUrl) },
                                )
                            } else {
                                ClientProfileScreen(
                                    viewModel { ClientProfileViewModel(container.profileApi) },
                                    firstName = user.firstName,
                                    onOpenBlock = { nav.navigate(Route.ClientBlock(it)) },
                                    onLogout = profileViewModel::logout,
                                    onOpenPrivacy = { uriHandler.openUri(container.privacyUrl) },
                                )
                            }
                        },
                    )
                }
            }
            composable<Route.Activity> {
                AllActivityScreen(
                    viewModel(key = "activity-all") { ActivityFeedViewModel(container.progressApi, null) },
                    onBack = { nav.popBackStack() },
                    onOpenItem = { nav.navigate(if (it.hasReview) Route.WorkoutReview(it.logId) else Route.LogSummary(it.logId, coach = true)) },
                )
            }
            composable<Route.CoachBlockHistory> { entry ->
                val route = entry.toRoute<Route.CoachBlockHistory>()
                val history = viewModel { BlockHistoryViewModel(container.progressApi, route.blockId) }
                ClientBlockScreen(
                    history,
                    onBack = { nav.popBackStack() },
                    onOpenWorkout = {},
                    onOpenLog = { nav.navigate(if (history.opensReview(it)) Route.WorkoutReview(it) else Route.LogSummary(it, coach = true)) },
                    clientName = route.clientName,
                )
            }
            sheet<Route.Export> { entry ->
                val clientId = entry.toRoute<Route.Export>().clientId
                ExportSheet(
                    viewModel { ExportViewModel(container.exportApi, container.fileSharer, clientId, ::deviceToday) },
                    onClose = { nav.popBackStack() },
                )
            }
            // 013 research R2: the results of a logged exercise; the progress replaces the sheet.
            sheet<Route.ExerciseResults> { entry ->
                val route = entry.toRoute<Route.ExerciseResults>()
                ExerciseResultsSheet(
                    viewModel { LogSummaryViewModel(container.logApi, route.logId, route.coach) },
                    logExerciseId = route.logExerciseId,
                    coach = route.coach,
                    onClose = { nav.popBackStack() },
                    onProgress = { target -> nav.navigate(target.route()) { popUpTo<Route.ExerciseResults> { inclusive = true } } },
                )
            }
            sheet<Route.ExerciseProgress> { entry ->
                val route = entry.toRoute<Route.ExerciseProgress>()
                ExerciseProgressSheet(
                    viewModel { ExerciseProgressViewModel(container.progressApi, route.exerciseId, route.clientId, route.plannedExerciseId) },
                    label = route.label,
                    prescription = route.prescription,
                    onClose = { nav.popBackStack() },
                )
            }
            composable<Route.ClientBlock> { entry ->
                val blockId = entry.toRoute<Route.ClientBlock>().blockId
                ClientBlockScreen(
                    viewModel { ClientBlockViewModel(container.planApi, blockId) },
                    onBack = { nav.popBackStack() },
                    onOpenWorkout = { nav.navigate(Route.WorkoutPreview(it)) },
                    onOpenLog = { nav.navigate(Route.LogSummary(it)) },
                )
            }
            composable<Route.WorkoutPreview> { entry ->
                val workoutId = entry.toRoute<Route.WorkoutPreview>().workoutId
                WorkoutPreviewScreen(
                    viewModel { WorkoutPreviewViewModel(container.planApi, workoutId) },
                    onBack = { nav.popBackStack() },
                    onStart = { workout ->
                        val userId = session?.user?.id ?: return@WorkoutPreviewScreen
                        workout.toActiveWorkout(WorkoutLogViewModel.newLogId(), userId, deviceToday())?.let {
                            container.pendingWorkout = it
                            nav.navigate(Route.LogFlow)
                        }
                    },
                    onProgress = { nav.navigate(it.route()) },
                )
            }
            navigation<Route.LogFlow>(startDestination = Route.WorkoutLog) {
                composable<Route.WorkoutLog> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@composable
                    LaunchedEffect(Unit) { if (!log.state.value.workout.started) nav.navigate(Route.CheckIn) }
                    WorkoutLogScreen(
                        log,
                        onSaved = { id ->
                            val coach = log.state.value.workout.loggingFor != null
                            nav.navigate(Route.LogSummary(id, coach)) { popUpTo<Route.LogFlow> { inclusive = true } }
                        },
                        onEnded = { nav.popBackStack<Route.LogFlow>(inclusive = true) },
                        onFeedback = { log.select(it); nav.navigate(Route.LogFeedback) },
                        onSwap = { log.openPicker(it, PickerPurpose.SWAP); nav.navigate(Route.LogSwap) },
                        onProgress = { nav.navigate(it.route()) },
                    )
                }
                sheet<Route.CheckIn> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    val w = log.state.value.workout
                    CheckInSheet(
                        log,
                        personName = w.loggingFor?.clientName ?: session?.user?.firstName.orEmpty(),
                        onClose = { nav.popBackStack<Route.LogFlow>(inclusive = true) },
                        onStarted = { nav.popBackStack() },
                    )
                }
                sheet<Route.LogFeedback> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    FeedbackSheet(
                        log,
                        onPickSet = { nav.navigate(Route.LogVideoSet) },
                        onClose = { nav.popBackStack() },
                        onRequestChange = {
                            log.state.value.selectedKey?.let { log.openPicker(it, PickerPurpose.REQUEST) }
                            nav.navigate(Route.LogRequest)
                        },
                    )
                }
                sheet<Route.LogVideoSet> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    VideoSetSheet(log, onClose = { nav.popBackStack() })
                }
                sheet<Route.LogSwap> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    SwapSheet(log, onClose = { nav.popBackStack() }, onFilter = { nav.navigate(Route.LogFilter) })
                }
                sheet<Route.LogRequest> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    RequestChangeSheet(log, onClose = { nav.popBackStack() }, onFilter = { nav.navigate(Route.LogFilter) })
                }
                sheet<Route.LogFilter> { entry ->
                    val log = nav.workoutLog(entry, container, session?.user?.id) ?: return@sheet
                    LogFilterSheet(log, onClose = { nav.popBackStack() })
                }
            }
            composable<Route.CoachLogStart> { entry ->
                val route = entry.toRoute<Route.CoachLogStart>()
                var failed by remember { mutableStateOf(false) }
                val coach = session?.user
                LaunchedEffect(failed) {
                    if (failed || coach == null) return@LaunchedEffect
                    when (val result = container.blockApi.block(route.blockId)) {
                        is ApiResult.Success -> {
                            val block = result.value
                            val week = block.weekOverview.firstOrNull { it.status == "CURRENT" }?.number ?: 1
                            val workout = block.workouts.firstOrNull { it.id == route.workoutId }
                            container.pendingWorkout = workout?.toActiveWorkout(
                                WorkoutLogViewModel.newLogId(), coach.id, coach.firstName, LoggingFor(route.clientId, route.clientName).takeUnless { route.self },
                                block.startDate, block.weeks, week, deviceToday(),
                            )
                            if (container.pendingWorkout != null) nav.navigate(Route.LogFlow) { popUpTo<Route.CoachLogStart> { inclusive = true } } else failed = true
                        }
                        else -> failed = true
                    }
                }
                LogItScreen {
                    LogItTopBar("", onBack = { nav.popBackStack() })
                    if (failed) LoadError(LogTexts.LOG_FAILED) { failed = false } else LoadingIndicator()
                }
            }
            composable<Route.LogSummary> { entry ->
                val route = entry.toRoute<Route.LogSummary>()
                WorkoutSummaryScreen(
                    viewModel { LogSummaryViewModel(container.logApi, route.logId, route.coach) },
                    onDone = { nav.popBackStack() },
                    onOpenFeedback = if (route.coach) null else ({ nav.navigate(Route.CoachFeedback(it)) }),
                    onOpenExercise = { nav.navigate(Route.ExerciseResults(route.logId, it, route.coach)) },
                    videoApi = container.videoApi,
                    onWatch = { url, label -> nav.navigate(Route.WatchVideo(url, label)) },
                )
            }
            composable<Route.FeedbackInbox> {
                FeedbackInboxScreen(
                    viewModel { FeedbackInboxViewModel(container.feedbackApi) },
                    onBack = { nav.popBackStack() },
                    onOpenReview = { nav.navigate(Route.WorkoutReview(it)) },
                )
            }
            composable<Route.WorkoutReview> { entry ->
                val logId = entry.toRoute<Route.WorkoutReview>().logId
                val user = session?.user
                if (user != null) {
                    WorkoutReviewScreen(
                        viewModel { WorkoutReviewViewModel(logId, container.feedbackApi, container.feedbackDrafts, user.id) },
                        coachInitial = user.firstName.take(1),
                        onBack = { nav.popBackStack() },
                        videoApi = container.videoApi,
                        onReviewVideo = { nav.navigate(Route.VideoReview(logId, it)) },
                        onOpenExercise = { nav.navigate(Route.ExerciseResults(logId, it, coach = true)) },
                    )
                }
            }
            composable<Route.VideoReview> { entry ->
                val route = entry.toRoute<Route.VideoReview>()
                VideoReviewScreen(
                    viewModel { VideoReviewViewModel(container.feedbackApi, container.videoApi, route.logId, route.videoId) },
                    container.videoApi,
                    coachInitial = session?.user?.firstName?.take(1).orEmpty(),
                    onBack = { nav.popBackStack() },
                )
            }
            composable<Route.WatchVideo> { entry ->
                val route = entry.toRoute<Route.WatchVideo>()
                WatchVideoScreen(route.streamUrl, route.label, onClose = { nav.popBackStack() })
            }
            composable<Route.CoachFeedback> { entry ->
                val logId = entry.toRoute<Route.CoachFeedback>().logId
                CoachFeedbackScreen(
                    viewModel { CoachFeedbackViewModel(container.feedbackApi, logId) },
                    clientInitial = session?.user?.firstName?.take(1).orEmpty(),
                    onBack = { nav.popBackStack() },
                    videoApi = container.videoApi,
                    onWatch = { url, label -> nav.navigate(Route.WatchVideo(url, label)) },
                )
            }
            composable<Route.ClientDetail> { entry ->
                val clientId = entry.toRoute<Route.ClientDetail>().clientId
                val detail = viewModel { ClientDetailViewModel(container.blockApi, clientId) }
                LaunchedEffect(Unit) { detail.refresh() }
                // 011 FR-001: the export is offered once the client has a logged workout.
                var exportable by remember { mutableStateOf(false) }
                LaunchedEffect(clientId) {
                    exportable = ((container.exportApi.summary(clientId) as? ApiResult.Success)?.value?.workoutsLogged ?: 0) > 0
                }
                ClientDetailScreen(
                    detail,
                    onExport = if (exportable) ({ nav.navigate(Route.Export(clientId)) }) else null,
                    onBack = { nav.popBackStack() },
                    onOpenBlock = { nav.navigate(Route.BlockFlow(clientId, blockId = it)) },
                    onNewBlock = { d ->
                        if (d.plan.latestBlock != null) nav.navigate(Route.NewBlock(clientId)) else nav.navigate(Route.BlockFlow(clientId))
                    },
                    onLog = { d, workoutId ->
                        d.plan.currentBlock?.let { nav.navigate(Route.CoachLogStart(clientId, d.firstName, it.id, workoutId, self = d.self)) }
                    },
                    onOpenLog = { nav.navigate(Route.LogSummary(it, coach = true)) },
                    onOpenReview = { nav.navigate(Route.WorkoutReview(it)) },
                    onOpenPastBlock = { id -> detail.state.value.detail?.let { nav.navigate(Route.CoachBlockHistory(id, it.firstName)) } },
                    onOpenDetails = { nav.navigate(Route.ClientDetails(clientId)) },
                )
            }
            sheet<Route.ClientDetails> { entry ->
                val clientId = entry.toRoute<Route.ClientDetails>().clientId
                ClientDetailsSheet(viewModel { ClientDetailViewModel(container.blockApi, clientId) }, onClose = { nav.popBackStack() })
            }
            sheet<Route.NewBlock> { entry ->
                val clientId = entry.toRoute<Route.NewBlock>().clientId
                val detailVm = viewModel { ClientDetailViewModel(container.blockApi, clientId) }
                LaunchedEffect(Unit) { detailVm.refresh() }
                val detailState by detailVm.state.collectAsStateWithLifecycle()
                val d = detailState.detail
                if (d == null || d.plan.latestBlock == null) {
                    // Until the client is loaded (or while moving on to an empty block) the sheet shows the indicator.
                    if (!detailState.failed) LogItSheet(title = "New block", onClose = { nav.popBackStack() }) { LoadingIndicator() }
                }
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
                        onOpenClientDetails = { nav.navigate(Route.ClientDetails(editor.clientId)) },
                    )
                }
                composable<Route.WorkoutEditor> { entry ->
                    val editor = nav.blockEditor(entry, container) ?: return@composable
                    WorkoutEditorScreen(
                        editor,
                        onLeave = { nav.popBackStack() },
                        onAddExercise = { nav.navigate(Route.ExercisePicker) },
                        onReplace = { nav.navigate(Route.ExercisePicker) },
                        onProgress = { e, label -> nav.navigate(editorProgress(editor.clientId, e, label).route()) },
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
                        onProgress = { e, label -> nav.navigate(editorProgress(editor.clientId, e, label).route()) },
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

/**
 * The logging view model owned by the [Route.LogFlow] graph entry, shared by its screens and sheets
 * (006 research R4). It starts from the workout being started, or from the stored workout in progress.
 */
@Composable
private fun NavHostController.workoutLog(entry: NavBackStackEntry, container: AppContainer, userId: String?): WorkoutLogViewModel? {
    val parent = remember(entry) { runCatching { getBackStackEntry<Route.LogFlow>() }.getOrNull() } ?: return null
    // Resolved once per flow, so the screens and sheets of the flow share the same starting workout.
    val start = viewModel(parent) {
        LogFlowStart(container.pendingWorkout.also { container.pendingWorkout = null } ?: userId?.let(container.activeWorkouts::load))
    }
    val initial = start.initial
    if (initial == null) {
        LaunchedEffect(Unit) { popBackStack<Route.LogFlow>(inclusive = true) }
        return null
    }
    return viewModel(parent) { WorkoutLogViewModel(initial, container.logApi, container.activeWorkouts, container.exerciseLibrary, uploads = container.uploads) }
}

/** The workout a [Route.LogFlow] started from: the one being started, or the stored workout in progress. */
private class LogFlowStart(val initial: ActiveWorkout?) : ViewModel()

/** Today on the device (the backend checks the date again, 006 FR-003). */
private fun deviceToday() = kotlin.time.Clock.System.todayIn(TimeZone.currentSystemDefault())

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
        hasRoute<Route.InviteSent>() || hasRoute<Route.ClientDetail>() || hasRoute<Route.ClientBlock>() || hasRoute<Route.WorkoutPreview>() ||
        hasRoute<Route.WorkoutLog>() || hasRoute<Route.CheckIn>() || hasRoute<Route.LogFeedback>() || hasRoute<Route.LogSwap>() ||
        hasRoute<Route.LogRequest>() || hasRoute<Route.LogFilter>() || hasRoute<Route.CoachLogStart>() || hasRoute<Route.LogSummary>() ||
        hasRoute<Route.FeedbackInbox>() || hasRoute<Route.WorkoutReview>() || hasRoute<Route.CoachFeedback>() ||
        hasRoute<Route.ExerciseProgress>() || hasRoute<Route.ExerciseResults>() || hasRoute<Route.CoachBlockHistory>() || hasRoute<Route.Activity>() || hasRoute<Route.NewBlock>() || hasRoute<Route.BlockForm>() ||
        hasRoute<Route.WorkoutEditor>() || hasRoute<Route.ExercisePicker>() || hasRoute<Route.ExerciseFilter>() || hasRoute<Route.AdjustCopied>() ||
        hasRoute<Route.LogVideoSet>() || hasRoute<Route.VideoReview>() || hasRoute<Route.WatchVideo>()

/** Replaces the whole back stack with [route]. */
private fun NavHostController.resetTo(route: Route) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

/** Back to a fresh login screen, optionally with the email prefilled (FR-023). */
private fun NavHostController.backToLogin(email: String?) = resetTo(Route.Login(email))

/** Items of recent activity on the coach's home (008 FR-021). */
private const val HOME_ACTIVITY = 4

/** The client's progress of an exercise of the block editor; the goal is the one being edited, so the latest prescription is used (008 FR-008). */
private fun editorProgress(clientId: String, e: DraftExercise, label: String) =
    ProgressTarget(e.exercise.id, label, BlockTexts.summary(e.prescription), clientId = clientId)
