package com.rostis.lick.core.network

import com.rostis.lick.protocol.ApiError
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/** Результат REST-запроса. Наверх из сетевого слоя исключения не выходят. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    /** Сервер ответил не 2xx. code — из тела {"code":"..."}, null если тела нет (например, 429 от RateLimit). */
    data class HttpError(val status: Int, val code: String?) : ApiResult<Nothing>

    /** Ответ не получен: нет сети, таймаут, сервер недоступен. */
    data class NetworkError(val cause: IOException) : ApiResult<Nothing>
}

/**
 * Выполняет запрос и раскладывает исход по ApiResult.
 * CancellationException не ловим: отмена корутины должна идти дальше.
 */
// TODO(mac): проверить, что ошибки Darwin-движка приходят как IOException
internal suspend inline fun <reified T> apiCall(request: () -> HttpResponse): ApiResult<T> {
    val response = try {
        request()
    } catch (e: IOException) {
        return ApiResult.NetworkError(e)
    }
    if (response.status.isSuccess()) return ApiResult.Success(response.body<T>())

    val code = try {
        response.body<ApiError>().code
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null   // тело пустое или не JSON: ContentNegotiation бросает JsonConvertException / NoTransformationFoundException
    }
    return ApiResult.HttpError(response.status.value, code)
}
