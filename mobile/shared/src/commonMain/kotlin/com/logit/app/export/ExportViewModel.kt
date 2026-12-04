package com.logit.app.export

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class ExportState(
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val summary: ExportSummary? = null,
    val choices: ExportChoices? = null,
    val exporting: Boolean = false,
    /** "No workouts logged in this period." or "Can't create the file. …" above the button (FR-013). */
    val message: String? = null,
    /** Name of the file the coach sent or saved from the share menu (FR-016); null until then. */
    val exported: String? = null,
)

/**
 * The export sheet (011 US1, US2): loads the header, keeps the choices, creates the file and hands
 * it to the share menu. A failed export keeps the settings; the button tries again (FR-013). When
 * the share menu reports the file was sent or saved, the sheet confirms it (FR-016).
 */
class ExportViewModel(
    private val api: ExportApi,
    private val sharer: FileSharer,
    private val clientId: String?,
    private val today: () -> LocalDate,
) : ViewModel() {
    private val _state = MutableStateFlow(ExportState())
    val state: StateFlow<ExportState> = _state.asStateFlow()

    val allClients: Boolean get() = clientId == null

    fun load() {
        _state.update { it.copy(loading = it.summary == null, loadFailed = false) }
        viewModelScope.launch {
            when (val result = api.summary(clientId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(loading = false, summary = result.value, choices = it.choices ?: ExportRules.defaults(result.value))
                }
                else -> _state.update { it.copy(loading = false, loadFailed = true) }
            }
        }
    }

    fun selectPeriod(period: ExportPeriod) = change { c ->
        if (period == ExportPeriod.RANGE && (c.from == null || c.to == null)) {
            val to = today()
            val from = _state.value.summary?.currentBlock?.startDate?.takeIf { it <= to } ?: to
            c.copy(period = period, from = from, to = to)
        } else {
            c.copy(period = period)
        }
    }

    fun setFrom(date: LocalDate) = change { it.copy(from = date) }

    fun setTo(date: LocalDate) = change { it.copy(to = date) }

    fun toggle(content: ExportContent) = change { c ->
        c.copy(content = if (content in c.content) c.content - content else c.content + content)
    }

    fun selectFormat(format: ExportFormat) = change { it.copy(format = format) }

    fun export() {
        val current = _state.value
        val choices = current.choices ?: return
        if (current.exporting || !ExportRules.canExport(choices)) return
        _state.update { it.copy(exporting = true, message = null, exported = null) }
        viewModelScope.launch {
            val message = when (val result = api.file(ExportRules.request(clientId, choices))) {
                is ApiResult.Success -> {
                    val file = result.value
                    val opened = sharer.share(file.fileName, file.format.mimeType, file.bytes) {
                        _state.update { it.copy(exported = file.fileName) }
                    }
                    if (opened) null else ExportRules.EXPORT_FAILED
                }
                is ApiResult.Failure -> if (result.code == NOTHING_TO_EXPORT) ExportRules.NOTHING_TO_EXPORT else ExportRules.EXPORT_FAILED
                ApiResult.NetworkError -> ExportRules.EXPORT_FAILED
            }
            _state.update { it.copy(exporting = false, message = message) }
        }
    }

    private fun change(transform: (ExportChoices) -> ExportChoices) {
        _state.update { s -> s.choices?.let { s.copy(choices = transform(it), message = null, exported = null) } ?: s }
    }

    private companion object {
        const val NOTHING_TO_EXPORT = "NOTHING_TO_EXPORT"
    }
}
