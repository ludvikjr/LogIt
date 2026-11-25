package com.logit.app

import com.logit.app.coach.CoachApi
import com.logit.app.coach.KtorCoachApi
import com.logit.app.auth.AuthApi
import com.logit.app.auth.KtorAuthApi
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
}
