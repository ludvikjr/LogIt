package com.logit.app.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Field error from a `422` problem response (contracts/auth-api.yaml, `Problem.errors`). */
@Serializable
data class FieldError(val field: String, val code: String)

@Serializable
internal data class ProblemBody(val code: String? = null, val errors: List<FieldError> = emptyList())

/** Result of an API call: the body, a problem with its `code`, or no connection. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    data class Failure(
        val status: Int,
        val code: String,
        val fieldErrors: List<FieldError> = emptyList(),
        val retryAfterSeconds: Long? = null,
    ) : ApiResult<Nothing>

    /** The server could not be reached or did not answer in time. */
    data object NetworkError : ApiResult<Nothing>
}

/** Ktor client for the LogIt REST API (research R9). The platform engine is picked automatically. */
class ApiClient(baseUrl: String) {
    @PublishedApi
    internal val json = Json { ignoreUnknownKeys = true }

    @PublishedApi
    internal val http = HttpClient {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
        }
        defaultRequest {
            url(baseUrl.trimEnd('/') + "/api/v1/")
            contentType(ContentType.Application.Json)
        }
    }

    suspend inline fun <reified T> call(noinline block: HttpRequestBuilder.() -> Unit): ApiResult<T> {
        val response: HttpResponse = try {
            http.request(block)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return ApiResult.NetworkError
        }
        if (!response.status.isSuccess()) return failure(response)
        return try {
            @Suppress("UNCHECKED_CAST")
            if (T::class == Unit::class) ApiResult.Success(Unit as T) else ApiResult.Success(response.body<T>())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ApiResult.NetworkError
        }
    }

    @PublishedApi
    internal suspend fun failure(response: HttpResponse): ApiResult.Failure {
        val problem = try {
            response.body<ProblemBody>()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ProblemBody()
        }
        return ApiResult.Failure(
            status = response.status.value,
            code = problem.code ?: "HTTP_${response.status.value}",
            fieldErrors = problem.errors,
            retryAfterSeconds = response.headers["Retry-After"]?.toLongOrNull(),
        )
    }
}
