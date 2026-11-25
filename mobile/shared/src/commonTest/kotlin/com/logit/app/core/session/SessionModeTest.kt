package com.logit.app.core.session

import com.logit.app.auth.SessionResponse
import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.client
import com.logit.app.testing.coach
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** App mode stored with the session (003 research R1, FR-014, FR-015). */
class SessionModeTest {
    private val ownCoach = coach.copy(ownTrainingEnabled = true)
    private val api = FakeAuthApi()

    @Test
    fun newLoginStartsInCoachModeEvenAfterClientMode() {
        val store = InMemorySessionStore(StoredSession("old", ownCoach, AppMode.CLIENT))
        val sessions = SessionManager(store, api)
        sessions.signIn(SessionResponse("new", ownCoach))
        assertEquals(AppMode.COACH, sessions.session.value?.mode)
        assertEquals(AppMode.COACH, store.stored?.mode)
    }

    @Test
    fun modeIsStoredAndRestoredWhileTheLoginLasts() {
        val store = InMemorySessionStore(StoredSession("t", ownCoach))
        SessionManager(store, api).setMode(AppMode.CLIENT)
        val reopened = SessionManager(store, api)
        assertEquals(AppMode.CLIENT, reopened.session.value?.effectiveMode)
    }

    @Test
    fun validationKeepsTheMode() = runTest {
        api.meResult = ApiResult.Success(ownCoach.copy(firstName = "Dave"))
        val sessions = SessionManager(InMemorySessionStore(StoredSession("t", ownCoach, AppMode.CLIENT)), api)
        sessions.validate()
        assertEquals(AppMode.CLIENT, sessions.session.value?.mode)
        assertEquals("Dave", sessions.session.value?.user?.firstName)
    }

    @Test
    fun logoutAndExpiredSessionRemoveTheMode() = runTest {
        val store = InMemorySessionStore(StoredSession("t", ownCoach, AppMode.CLIENT))
        SessionManager(store, api).logout()
        assertNull(store.stored)

        store.stored = StoredSession("t", ownCoach, AppMode.CLIENT)
        api.meResult = ApiResult.Failure(401, "UNAUTHENTICATED")
        SessionManager(store, api).validate()
        assertNull(store.stored)
    }

    @Test
    fun sessionStoredBeforeTheModeExistedLoadsInCoachMode() {
        val json = """{"token":"t","user":{"id":"c1","email":"d@example.com","firstName":"David","lastName":"Cerny","role":"COACH","ownTrainingEnabled":true}}"""
        assertEquals(AppMode.COACH, Json.decodeFromString(StoredSession.serializer(), json).mode)
    }

    @Test
    fun onlyCoachWithOwnTrainingCanBeInClientMode() {
        assertEquals(AppMode.COACH, StoredSession("t", client, AppMode.CLIENT).effectiveMode)
        assertEquals(AppMode.COACH, StoredSession("t", coach, AppMode.CLIENT).effectiveMode)
        assertEquals(AppMode.CLIENT, StoredSession("t", ownCoach, AppMode.CLIENT).effectiveMode)
    }

    @Test
    fun switchingToTheSameModeDoesNotSaveAgain() {
        var saves = 0
        val store = object : SessionStore {
            var stored: StoredSession? = StoredSession("t", ownCoach)
            override fun load() = stored
            override fun save(session: StoredSession) { saves++; stored = session }
            override fun clear() { stored = null }
        }
        val sessions = SessionManager(store, api)
        sessions.setMode(AppMode.CLIENT)
        sessions.setMode(AppMode.CLIENT)
        assertEquals(1, saves)
    }
}
