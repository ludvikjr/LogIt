package com.logit.app

import com.logit.app.coach.CoachApi
import com.logit.app.coach.KtorCoachApi
import com.logit.app.auth.AuthApi
import com.logit.app.auth.KtorAuthApi
import com.logit.app.block.BlockApi
import com.logit.app.block.ExerciseLibrary
import com.logit.app.block.KtorBlockApi
import com.logit.app.plan.KtorPlanApi
import com.logit.app.plan.PlanApi
import com.logit.app.core.network.ApiClient
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.SessionStore
import com.logit.app.core.storage.InMemoryTextStore
import com.logit.app.core.storage.SecureTextStore
import com.logit.app.feedback.FeedbackApi
import com.logit.app.feedback.FeedbackDraftStore
import com.logit.app.feedback.KtorFeedbackApi
import com.logit.app.log.ActiveWorkoutStore
import com.logit.app.log.KtorLogApi
import com.logit.app.log.LogApi
import com.logit.app.invite.InviteApi
import com.logit.app.invite.KtorInviteApi

/** Manual dependency wiring (research R9). Created once per app process by the platform entry point. */
class AppContainer(
    apiBaseUrl: String,
    sessionStore: SessionStore,
    workoutStore: SecureTextStore = InMemoryTextStore(),
    draftStore: SecureTextStore = InMemoryTextStore(),
    videoReducer: com.logit.app.video.VideoReducer = com.logit.app.video.UnsupportedVideoReducer,
    /** Opens the system share menu for exported files (011 research R9). */
    val fileSharer: com.logit.app.export.FileSharer = com.logit.app.export.UnsupportedFileSharer,
) {
    private val apiClient = ApiClient(apiBaseUrl)
    /** The Privacy Policy page of the backend (009 FR-006a, 001 research R13). */
    val privacyUrl: String = apiBaseUrl.trimEnd('/') + "/legal/privacy"
    val authApi: AuthApi = KtorAuthApi(apiClient)
    val sessions = SessionManager(sessionStore, authApi)
    val coachApi: CoachApi = KtorCoachApi(apiClient, sessions)
    val inviteApi: InviteApi = KtorInviteApi(apiClient)
    val blockApi: BlockApi = KtorBlockApi(apiClient, sessions)
    val planApi: PlanApi = KtorPlanApi(apiClient, sessions)
    val logApi: LogApi = KtorLogApi(apiClient, sessions)
    val feedbackApi: FeedbackApi = KtorFeedbackApi(apiClient, sessions)
    val progressApi: com.logit.app.progress.ProgressApi = com.logit.app.progress.KtorProgressApi(apiClient, sessions)
    val profileApi: com.logit.app.profile.ProfileApi = com.logit.app.profile.KtorProfileApi(apiClient, sessions)
    val videoApi: com.logit.app.video.VideoApi = com.logit.app.video.KtorVideoApi(apiClient, sessions, apiBaseUrl)
    val exportApi: com.logit.app.export.ExportApi = com.logit.app.export.KtorExportApi(apiClient, sessions)

    /** Video uploads of the session; they continue after the workout is saved (010 research R4). */
    val uploads = com.logit.app.video.UploadQueue(videoApi, videoReducer, kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default))

    /** The workout in progress, encrypted on the device; deleted on logout (006 research R4). */
    val activeWorkouts = ActiveWorkoutStore(workoutStore).also { store -> sessions.onLogout { store.clear() } }

    /** The coach's unsent comments and feedback, encrypted on the device; deleted on logout (007 research R5). */
    val feedbackDrafts = FeedbackDraftStore(draftStore).also { store -> sessions.onLogout { store.clear() } }

    /** A workout about to be started; the logging flow takes it, or the stored one when resuming. */
    var pendingWorkout: com.logit.app.log.ActiveWorkout? = null

    /** The stored workout in progress is opened once per app start (006 FR-017). */
    var resumeChecked = false

    /** Loaded once and searched locally (004 research R2). */
    val exerciseLibrary = ExerciseLibrary(blockApi)
}
