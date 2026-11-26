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
import com.logit.app.invite.InviteApi
import com.logit.app.invite.KtorInviteApi

/** Manual dependency wiring (research R9). Created once per app process by the platform entry point. */
class AppContainer(apiBaseUrl: String, sessionStore: SessionStore) {
    private val apiClient = ApiClient(apiBaseUrl)
    val authApi: AuthApi = KtorAuthApi(apiClient)
    val sessions = SessionManager(sessionStore, authApi)
    val coachApi: CoachApi = KtorCoachApi(apiClient, sessions)
    val inviteApi: InviteApi = KtorInviteApi(apiClient)
    val blockApi: BlockApi = KtorBlockApi(apiClient, sessions)
    val planApi: PlanApi = KtorPlanApi(apiClient, sessions)

    /** Loaded once and searched locally (004 research R2). */
    val exerciseLibrary = ExerciseLibrary(blockApi)
}
