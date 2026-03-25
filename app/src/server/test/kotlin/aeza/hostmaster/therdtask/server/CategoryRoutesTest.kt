package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.model.AuthResponse
import aeza.hostmaster.therdtask.server.model.CategoryResponse
import aeza.hostmaster.therdtask.server.model.ErrorResponse
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryRoutesTest {
    @Test
    fun categoryCrudShouldWork() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository(), InMemoryCategoryRepository())
        }

        val token = registerAndGetToken()

        val created = client.post("/api/categories") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"name":"Work"}""")
        }

        assertEquals(HttpStatusCode.Created, created.status)
        val createdBody = created.body<CategoryResponse>()

        val list = client.get("/api/categories") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, list.status)
        assertEquals(1, list.body<List<CategoryResponse>>().size)

        val updated = client.put("/api/categories/${createdBody.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"name":"Personal"}""")
        }
        assertEquals(HttpStatusCode.OK, updated.status)
        assertEquals("Personal", updated.body<CategoryResponse>().name)

        val deleted = client.delete("/api/categories/${createdBody.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NoContent, deleted.status)
    }

    @Test
    fun createCategoryShouldReturn400ForShortName() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository(), InMemoryCategoryRepository())
        }

        val token = registerAndGetToken()

        val response = client.post("/api/categories") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"name":"a"}""")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(
            "Category name must be between 2 and 128 characters",
            response.body<ErrorResponse>().message
        )
    }

    private suspend fun io.ktor.client.HttpClient.registerAndGetToken(): String {
        val response = post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"user","email":"category@mail.com","password":"Password123"}""")
        }
        return response.body<AuthResponse>().token
    }
}
