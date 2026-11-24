package com.logit.app.auth.login

import com.logit.app.auth.AuthMessages
import com.logit.app.auth.SessionResponse
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.StoredSession
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import com.logit.app.testing.client
import com.logit.app.testing.coach
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US2 (UC10 main flow, 4a; FR-003 – FR-007) and startup routing (research R11). */
class LoginViewModelTest : MainDispatcherTest() {
    private val api = FakeAuthApi()
    private val store = InMemorySessionStore()
    private val sessions = SessionManager(store, api)

    private fun vm(email: String? = null) = LoginViewModel(api, sessions, email).apply {
        if (email == null) onEmailChange("Jana@Example.com ")
        onPasswordChange("correct horse battery")
    }

    @Test
    fun successStoresTheSessionWithTheRole() {
        api.loginResult = ApiResult.Success(SessionResponse("t", client))
        val vm = vm()
        vm.submit()
        assertEquals("CLIENT", vm.state.value.loggedIn?.role)
        assertEquals("t", store.stored?.token)
        assertTrue("login:jana@example.com" in api.calls)
    }

    @Test
    fun invalidCredentialsKeepTheEmail() {
        api.loginResult = ApiResult.Failure(401, "INVALID_CREDENTIALS")
        val vm = vm()
        vm.submit()
        assertEquals(AuthMessages.INVALID_CREDENTIALS, vm.state.value.error)
        assertEquals("Jana@Example.com ", vm.state.value.email)
        assertNull(vm.state.value.loggedIn)
    }

    @Test
    fun lockoutTellsHowLongToWait() {
        api.loginResult = ApiResult.Failure(429, "TOO_MANY_ATTEMPTS", retryAfterSeconds = 840)
        val vm = vm()
        vm.submit()
        assertEquals("Too many failed attempts. Try again in 14 minutes.", vm.state.value.error)
    }

    @Test
    fun networkErrorKeepsTheValuesAndOffersRetry() {
        api.loginResult = ApiResult.NetworkError
        val vm = vm()
        vm.submit()
        val s = vm.state.value
        assertTrue(s.networkError)
        assertEquals("correct horse battery", s.password)
    }

    @Test
    fun emailIsPrefilledAfterPasswordReset() {
        assertEquals("david@example.com", LoginViewModel(api, sessions, "david@example.com").state.value.email)
    }

    @Test
    fun startupKeepsAValidSessionAndRefreshesTheUser() = runTest {
        store.stored = StoredSession("t", coach.copy(firstName = "Old"))
        val sessions = SessionManager(store, api)
        sessions.validate()
        assertEquals("David", sessions.session.value?.user?.firstName)
    }

    @Test
    fun startupEndsAnExpiredSession() = runTest {
        store.stored = StoredSession("t", coach)
        api.meResult = ApiResult.Failure(401, "UNAUTHENTICATED")
        val sessions = SessionManager(store, api)
        sessions.validate()
        assertNull(sessions.session.value)
        assertNull(store.stored)
    }

    @Test
    fun startupOfflineKeepsTheCachedSession() = runTest {
        store.stored = StoredSession("t", coach)
        api.meResult = ApiResult.NetworkError
        val sessions = SessionManager(store, api)
        sessions.validate()
        assertNotNull(sessions.session.value)
    }
}
