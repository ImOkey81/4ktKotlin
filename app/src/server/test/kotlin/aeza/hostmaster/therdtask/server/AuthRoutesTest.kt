package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.model.AuthResponse
import aeza.hostmaster.therdtask.server.model.ErrorResponse
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuthRoutesTest {
    @Test
    fun registerShouldCreateUserAndReturnToken() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val response = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","email":"user@mail.com","password":"Password123"}""")
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val body = response.body<AuthResponse>()
        assertTrue(body.token.isNotBlank())
        assertEquals("user@mail.com", body.email)
    }

    @Test
    fun loginShouldReturnTokenForValidCredentials() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","email":"user@mail.com","password":"Password123"}""")
        }

        val response = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"user@mail.com","password":"Password123"}""")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.body<AuthResponse>()
        assertTrue(body.token.isNotBlank())
    }

    @Test
    fun protectedEndpointWithoutTokenShouldReturn401() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val response = client.get("/api/tasks")
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun protectedEndpointWithTokenShouldReturn200() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val registerResponse = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","email":"user@mail.com","password":"Password123"}""")
        }
        val token = registerResponse.body<AuthResponse>().token

        val response = client.get("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun loginWithWrongPasswordShouldReturn401() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        client.post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","email":"user@mail.com","password":"Password123"}""")
        }

        val response = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"user@mail.com","password":"wrong"}""")
        }

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        val body = response.body<ErrorResponse>()
        assertEquals("Invalid credentials", body.message)
    }
}
