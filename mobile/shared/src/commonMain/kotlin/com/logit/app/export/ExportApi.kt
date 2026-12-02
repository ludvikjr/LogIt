package com.logit.app.export

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.url
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

// Models of 011 contracts/export-api.yaml.

@Serializable
data class CurrentBlock(val name: String, val startDate: LocalDate, val endDate: LocalDate)

@Serializable
data class ExportSummary(
    val clientCount: Int,
    val clientName: String? = null,
    val blockCount: Int = 0,
    val workoutsLogged: Int = 0,
    val hasCurrentBlock: Boolean = false,
    val currentBlock: CurrentBlock? = null,
    val firstBlockStart: LocalDate? = null,
)

enum class ExportPeriod { CURRENT_BLOCK, ALL_BLOCKS, RANGE }

enum class ExportContent { SETS, RPE, COMMENTS, VIDEOS }

enum class ExportFormat(val mimeType: String, val extension: String) {
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
    CSV("text/csv", "csv"),
}

/** One export (data-model.md `ExportRequest`); [clientId] null means all active clients. */
data class ExportRequest(
    val clientId: String?,
    val period: ExportPeriod,
    val from: LocalDate?,
    val to: LocalDate?,
    val content: Set<ExportContent>,
    val format: ExportFormat,
)

/** The downloaded file; never logged (it holds health data). */
class ExportedFile(val fileName: String, val format: ExportFormat, val bytes: ByteArray) {
    override fun toString() = "ExportedFile(format=$format, size=${bytes.size})"
}

interface ExportApi {
    suspend fun summary(clientId: String?): ApiResult<ExportSummary>

    /** The file, or a `422 NOTHING_TO_EXPORT` failure when the period has no performed set. */
    suspend fun file(request: ExportRequest): ApiResult<ExportedFile>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorExportApi(private val client: ApiClient, private val sessions: SessionManager) : ExportApi {

    override suspend fun summary(clientId: String?) = authorized<ExportSummary> { token ->
        client.call { method = HttpMethod.Get; url("coach/exports/summary" + (clientId?.let { "?clientId=$it" } ?: "")); bearerAuth(token) }
    }

    override suspend fun file(request: ExportRequest) = authorized<ExportedFile> { token ->
        val response = try {
            client.http.request {
                method = HttpMethod.Get
                url("coach/exports/file?" + query(request))
                bearerAuth(token)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return@authorized ApiResult.NetworkError
        }
        if (!response.status.isSuccess()) return@authorized client.failure(response)
        try {
            val name = fileName(response.headers[HttpHeaders.ContentDisposition]) ?: "logit-export.${request.format.extension}"
            ApiResult.Success(ExportedFile(name, request.format, response.readRawBytes()))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ApiResult.NetworkError
        }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }

    companion object {
        fun query(request: ExportRequest): String = buildList {
            request.clientId?.let { add("clientId=$it") }
            add("period=${request.period.name}")
            request.from?.let { add("from=$it") }
            request.to?.let { add("to=$it") }
            add("content=" + ExportContent.entries.filter { it in request.content }.joinToString(",") { it.name })
            add("format=${request.format.name}")
        }.joinToString("&")

        /** The plain `filename` of a `Content-Disposition` header (research R7: always ASCII). */
        fun fileName(header: String?): String? =
            header?.split(';')?.map { it.trim() }?.firstOrNull { it.startsWith("filename=") }
                ?.removePrefix("filename=")?.trim('"')?.takeIf { it.isNotBlank() && '/' !in it && '\\' !in it }
    }
}
