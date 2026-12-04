package com.logit.app.export

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeExportApi
import com.logit.app.testing.FakeFileSharer
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Creating and sharing the file, the 6a states and the confirmation (011 FR-009, FR-013, FR-016). */
class ExportViewModelTest : MainDispatcherTest() {
    private val today = LocalDate(2026, 12, 2)

    private fun vm(api: FakeExportApi = FakeExportApi(), sharer: FakeFileSharer = FakeFileSharer(), clientId: String? = "c1") =
        ExportViewModel(api, sharer, clientId) { today }.also { it.load() }

    @Test
    fun theFileIsSharedWithItsName() {
        val api = FakeExportApi()
        val sharer = FakeFileSharer()
        val vm = vm(api, sharer)
        vm.export()
        assertEquals(listOf("logit-jana.xlsx" to ExportFormat.XLSX.mimeType), sharer.shared)
        assertEquals("c1", api.requests.single().clientId)
        assertNull(vm.state.value.message)
    }

    @Test
    fun theExportIsConfirmedOnlyAfterTheShareMenuReportsIt() {
        val sharer = FakeFileSharer()
        val vm = vm(sharer = sharer)
        vm.export()
        assertNull(vm.state.value.exported)
        sharer.onShared!!.invoke()
        assertEquals("logit-jana.xlsx", vm.state.value.exported)
        vm.selectFormat(ExportFormat.CSV)
        assertNull(vm.state.value.exported)
    }

    @Test
    fun nothingToExportAndFailuresKeepTheSettings() {
        val api = FakeExportApi().apply { fileResult = ApiResult.Failure(422, "NOTHING_TO_EXPORT") }
        val vm = vm(api)
        vm.selectFormat(ExportFormat.CSV)
        vm.export()
        assertEquals(ExportRules.NOTHING_TO_EXPORT, vm.state.value.message)
        assertEquals(ExportFormat.CSV, vm.state.value.choices?.format)
        api.fileResult = ApiResult.NetworkError
        vm.export()
        assertEquals(ExportRules.EXPORT_FAILED, vm.state.value.message)
        vm.toggle(ExportContent.VIDEOS)
        assertNull(vm.state.value.message)
        assertTrue(ExportContent.VIDEOS in vm.state.value.choices!!.content)
    }

    @Test
    fun aShareFailureIsReported() {
        val vm = vm(sharer = FakeFileSharer(result = false))
        vm.export()
        assertEquals(ExportRules.EXPORT_FAILED, vm.state.value.message)
    }

    @Test
    fun aCustomRangeStartsWithTodayAndAnInvalidRangeIsNotSent() {
        val api = FakeExportApi()
        val vm = vm(api)
        vm.selectPeriod(ExportPeriod.RANGE)
        assertEquals(today, vm.state.value.choices?.to)
        vm.setFrom(LocalDate(2026, 12, 5))
        vm.export()
        assertTrue(api.requests.isEmpty())
    }

    @Test
    fun allClientsLoadTheirSummary() {
        val api = FakeExportApi()
        val vm = vm(api, clientId = null)
        assertEquals(listOf("summary:null"), api.calls)
        assertTrue(vm.allClients)
    }
}
