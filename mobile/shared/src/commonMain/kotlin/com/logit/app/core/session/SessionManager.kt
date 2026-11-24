package com.logit.app.core.session

import com.logit.app.auth.AuthApi
import com.logit.app.auth.CurrentUser
import com.logit.app.auth.SessionResponse
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/** The login on this device: session token and the cached user for offline routing (research R10). */
@Serializable
data class StoredSession(val token: String, val user: CurrentUser) {
    override fun toString() = "StoredSession(token=***, user=${user.id})"
}

/** Secure device storage of the session (iOS Keychain, Android Keystore-encrypted preferences). */
interface SessionStore {
    fun load(): StoredSession?
    fun save(session: StoredSession)
    fun clear()
}

/** Holds the current session; the app shows the login screen whenever it becomes null. */
class SessionManager(private val store: SessionStore, private val api: AuthApi) {
    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<StoredSession?> = _session.asStateFlow()

    fun signIn(response: SessionResponse) {
        val session = StoredSession(response.token, response.user)
        store.save(session)
        _session.value = session
    }

    /**
     * Validates the stored session on app start (research R11). An expired or revoked session
     * ends the login; without a connection the cached session is kept.
     */
    suspend fun validate() {
        val current = _session.value ?: return
        when (val result = api.me(current.token)) {
            is ApiResult.Success -> {
                val updated = current.copy(user = result.value)
                store.save(updated)
                _session.value = updated
            }
            is ApiResult.Failure -> if (result.status == 401) clear()
            ApiResult.NetworkError -> Unit
        }
    }

    /** Ends the login on this device; the local session is removed even when offline (FR-024). */
    suspend fun logout() {
        val current = _session.value ?: return
        clear()
        api.logout(current.token)
    }

    fun clear() {
        store.clear()
        _session.value = null
    }
}
