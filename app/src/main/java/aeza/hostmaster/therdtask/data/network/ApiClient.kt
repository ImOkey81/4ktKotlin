package aeza.hostmaster.therdtask.data.network

import aeza.hostmaster.therdtask.BuildConfig
import aeza.hostmaster.therdtask.data.local.SessionStorage
import com.fasterxml.jackson.databind.DeserializationFeature
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.jackson.jackson

class ApiClient(sessionStorage: SessionStorage) {
    private val sessionStorage = sessionStorage

    val httpClient: HttpClient = HttpClient(CIO) {
        expectSuccess = false

        install(ContentNegotiation) {
            jackson {
                configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            }
        }

        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    println(message)
                }
            }
            level = LogLevel.INFO
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 15_000
        }

        defaultRequest {
            url(BuildConfig.API_BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun applyAuth(builder: HttpRequestBuilder) {
        sessionStorage.readToken()
            ?.takeIf { it.isNotBlank() }
            ?.let { builder.bearerAuth(it) }
    }
}
