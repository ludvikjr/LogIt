package com.logit.app.home

import com.logit.app.core.session.AppMode
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.StoredSession
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.FakeCoachApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.coach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Switching modes is local and changes no data (003 US1, FR-008, FR-009, FR-012). */
class ModeSwitchTest {
    private val ownCoach = coach.copy(ownTrainingEnabled = true)
    private val authApi = FakeAuthApi()
    private val coachApi = FakeCoachApi()
    private val store = InMemorySessionStore(StoredSession("t", ownCoach))
    private val sessions = SessionManager(store, authApi)

    @Test
    fun switchingToClientModeAndBackMakesNoRequests() {
        sessions.setMode(AppMode.CLIENT)
        assertEquals(AppMode.CLIENT, sessions.session.value?.effectiveMode)
        sessions.setMode(AppMode.COACH)
        assertEquals(AppMode.COACH, sessions.session.value?.effectiveMode)
        assertTrue(authApi.calls.isEmpty())
        assertTrue(coachApi.calls.isEmpty())
    }

    @Test
    fun switchingKeepsTokenAndUser() {
        sessions.setMode(AppMode.CLIENT)
        assertEquals(StoredSession("t", ownCoach, AppMode.CLIENT), store.stored)
    }
}
