package com.logit.app.core.session

import com.logit.app.auth.AuthApi
import com.logit.app.auth.CurrentUser
import com.logit.app.auth.SessionResponse
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/** Whether a coach uses the app as a coach or as their own client (003 research R1). */
enum class AppMode { COACH, CLIENT }

/**
 * The login on this device: session token, the cached user for offline routing (001 research R10)
 * and the app mode, which lives exactly as long as the login (003 FR-014, FR-015).
 */
@Serializable
data class StoredSession(val token: String, val user: CurrentUser, val mode: AppMode = AppMode.COACH) {
    /** Client mode only for a coach with own training; otherwise the shell of the user's role. */
    val effectiveMode: AppMode
        get() = if (mode == AppMode.CLIENT && user.isCoach && user.ownTrainingEnabled) AppMode.CLIENT else AppMode.COACH

    override fun toString() = "StoredSession(token=***, user=${user.id}, mode=$mode)"
}

/** Secure device storage of the session (iOS Keychain, Android Keystore-encrypted preferences). */
interface SessionStore {
    fun load(): StoredSession?
    fun save(session: StoredSession)
    fun clear()
}

/** Holds the current session; the app shows the login screen whenever it becomes null. */
class SessionManager(private val store: SessionStore, private val api: AuthApi) {
    /**
     * Called on an explicit logout, e.g. to delete the workout in progress (006 FR-017) and the
     * coach's unsent feedback drafts (007 FR-014).
     */
    private val logoutListeners = mutableListOf<() -> Unit>()

    fun onLogout(listener: () -> Unit) {
        logoutListeners += listener
    }

    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<StoredSession?> = _session.asStateFlow()

    /** Every new login starts in coach mode (003 FR-014). */
    fun signIn(response: SessionResponse) {
        update(StoredSession(response.token, response.user))
    }

    /** Switches between coach mode and client mode; the mode is kept while the login lasts (003 FR-015). */
    fun setMode(mode: AppMode) {
        val current = _session.value ?: return
        if (current.mode != mode) update(current.copy(mode = mode))
    }

    /** Replaces the cached user, e.g. after own training was turned on (003 research R4). */
    fun updateUser(user: CurrentUser) {
        val current = _session.value ?: return
        update(current.copy(user = user))
    }

    /**
     * Validates the stored session on app start (research R11). An expired or revoked session
     * ends the login; without a connection the cached session is kept.
     */
    suspend fun validate() {
        val current = _session.value ?: return
        when (val result = api.me(current.token)) {
            is ApiResult.Success -> _session.value?.let { update(it.copy(user = result.value)) }
            is ApiResult.Failure -> if (result.status == 401) clear()
            ApiResult.NetworkError -> Unit
        }
    }

    /** Ends the login on this device; the local session is removed even when offline (FR-024). */
    suspend fun logout() {
        val current = _session.value ?: return
        clear()
        logoutListeners.forEach { it() }
        api.logout(current.token)
    }

    private fun update(session: StoredSession) {
        store.save(session)
        _session.value = session
    }

    fun clear() {
        store.clear()
        _session.value = null
    }
}

/** [SessionStore] on top of an encrypted text store; unreadable data is discarded. */
class TextSessionStore(private val store: com.logit.app.core.storage.SecureTextStore) : SessionStore {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    override fun load(): StoredSession? {
        val text = store.read() ?: return null
        return try {
            json.decodeFromString(StoredSession.serializer(), text)
        } catch (_: Exception) {
            store.delete()
            null
        }
    }

    override fun save(session: StoredSession) = store.write(json.encodeToString(StoredSession.serializer(), session))

    override fun clear() = store.delete()
}
