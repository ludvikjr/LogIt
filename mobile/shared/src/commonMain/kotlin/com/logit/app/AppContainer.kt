package com.logit.app

import com.logit.app.auth.AuthApi
import com.logit.app.auth.KtorAuthApi
import com.logit.app.core.network.ApiClient
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.SessionStore

/** Manual dependency wiring (research R9). Created once per app process by the platform entry point. */
class AppContainer(apiBaseUrl: String, sessionStore: SessionStore) {
    val authApi: AuthApi = KtorAuthApi(ApiClient(apiBaseUrl))
    val sessions = SessionManager(sessionStore, authApi)
}
