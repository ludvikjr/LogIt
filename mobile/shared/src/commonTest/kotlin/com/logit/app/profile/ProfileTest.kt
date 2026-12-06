package com.logit.app.profile

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeProfileApi
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The "since" text and loading of both profiles with an error and a retry (009 FR-001, FR-004,
 * FR-012); the client's details in the profile response (012 FR-001).
 */
class ProfileTest : MainDispatcherTest() {

    @Test
    fun sinceShowsTheFullMonthAndYear() {
        assertEquals("Client since July 2026", ProfileTexts.since("Client", LocalDate(2026, 7, 15)))
        assertEquals("Coach since March 2026", ProfileTexts.since("Coach", LocalDate(2026, 3, 1)))
    }

    @Test
    fun theClientProfileLoadsAfterAFailedAttempt() {
        val api = FakeProfileApi()
        val vm = ClientProfileViewModel(api)
        vm.refresh()
        assertTrue(vm.state.value.failed)
        val profile = ClientProfile("Ludvik", LocalDate(2026, 7, 15), ProfileCoach("David"), ProfileBlock("b1", "Strength Foundations"))
        api.clientResult = ApiResult.Success(profile)
        vm.refresh()
        assertEquals(profile, vm.state.value.value)
        assertEquals(false, vm.state.value.failed)
    }

    @Test
    fun theCoachProfileReadsTheCoachEndpoint() {
        val api = FakeProfileApi().apply { coachResult = ApiResult.Success(CoachProfile("David", "Černý", LocalDate(2026, 3, 1), 6, 5, 214)) }
        val vm = CoachProfileViewModel(api)
        vm.refresh()
        assertEquals(listOf("coach"), api.calls)
        assertEquals(214, vm.state.value.value?.reviewed)
    }

    @Test
    fun theClientProfileReadsTheDetailsAndAProfileWithoutThem() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val withDetails = json.decodeFromString<ClientProfile>(
            """{"firstName":"Jana","clientSince":"2026-07-14","details":{"email":"jana@example.com","dateOfBirth":"1996-03-04",""" +
                """"heightCm":182,"weightKg":80.5,"phone":null,"enteredAt":"2026-07-14"}}""",
        )
        assertEquals(ClientDetails("jana@example.com", LocalDate(1996, 3, 4), 182, 80.5, null, LocalDate(2026, 7, 14)), withDetails.details)
        val without = json.decodeFromString<ClientProfile>("""{"firstName":"Jana","clientSince":"2026-07-14"}""")
        assertEquals(null, without.details)
    }
}
