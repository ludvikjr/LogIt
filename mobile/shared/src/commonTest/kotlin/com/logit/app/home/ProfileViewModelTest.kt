package com.logit.app.home

import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.StoredSession
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import com.logit.app.testing.coach
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US4 (UC10 5a, FR-024). */
class ProfileViewModelTest : MainDispatcherTest() {
    private val api = FakeAuthApi()
    private val store = InMemorySessionStore(StoredSession("t", coach))
    private val sessions = SessionManager(store, api)

    @Test
    fun logoutEndsTheSessionOnTheServerAndOnTheDevice() {
        ProfileViewModel(sessions).logout()
        assertTrue("logout" in api.calls)
        assertNull(sessions.session.value)
        assertNull(store.stored)
    }

    @Test
    fun logoutWorksOffline() {
        api.logoutResult = ApiResult.NetworkError
        ProfileViewModel(sessions).logout()
        assertNull(sessions.session.value)
        assertNull(store.stored)
    }
}
