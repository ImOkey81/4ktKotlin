package aeza.hostmaster.therdtask.data.repository

import aeza.hostmaster.therdtask.data.local.SessionStorage
import aeza.hostmaster.therdtask.data.model.AuthResponseDto
import aeza.hostmaster.therdtask.data.model.ErrorResponseDto
import aeza.hostmaster.therdtask.data.model.LoginRequestDto
import aeza.hostmaster.therdtask.data.model.RegisterRequestDto
import aeza.hostmaster.therdtask.data.network.ApiClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode

class AuthRepository(
    private val apiClient: ApiClient,
    private val sessionStorage: SessionStorage
) {
    val tokenFlow = sessionStorage.tokenFlow

    suspend fun hasSavedToken(): Boolean = !sessionStorage.readToken().isNullOrBlank()

    suspend fun register(username: String, email: String, password: String) {
        val response = apiClient.httpClient.post("/api/auth/register") {
            setBody(RegisterRequestDto(username = username, email = email, password = password))
        }

        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }

        val auth = response.body<AuthResponseDto>()
        sessionStorage.saveSession(auth.token, auth.email)
    }

    suspend fun login(email: String, password: String) {
        val response = apiClient.httpClient.post("/api/auth/login") {
            setBody(LoginRequestDto(email = email, password = password))
        }

        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }

        val auth = response.body<AuthResponseDto>()
        sessionStorage.saveSession(auth.token, auth.email)
    }

    suspend fun logout() {
        sessionStorage.clearSession()
    }
}

private suspend fun io.ktor.client.statement.HttpResponse.errorMessage(): String {
    return try {
        body<ErrorResponseDto>().message
    } catch (_: Throwable) {
        when (status) {
            HttpStatusCode.Unauthorized -> "Сессия истекла. Войдите снова."
            HttpStatusCode.NotFound -> "Ресурс не найден."
            else -> "Ошибка сервера (${status.value})"
        }
    }
}

private fun io.ktor.http.HttpStatusCode.isSuccessful(): Boolean {
    return value in 200..299
}
