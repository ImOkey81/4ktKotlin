package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.model.AuthResponse
import aeza.hostmaster.therdtask.server.model.ErrorResponse
import aeza.hostmaster.therdtask.server.model.TaskResponse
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
import kotlin.test.assertTrue

class TaskRoutesUnitTest {
    @Test
    fun getTasksShouldReturnCreatedTask() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        client.post("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Task 1","description":"Desc"}""")
        }

        val response = client.get("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val tasks = response.body<List<TaskResponse>>()
        assertEquals(1, tasks.size)
        assertEquals("Task 1", tasks.first().title)
    }

    @Test
    fun postTasksShouldReturn400ForBlankTitle() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        val response = client.post("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"   ","description":"Desc"}""")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun putTaskShouldUpdateTask() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        val created = client.post("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Task 1","description":"Desc"}""")
        }.body<TaskResponse>()

        val response = client.put("/api/tasks/${created.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Task 1 updated","completed":true}""")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<TaskResponse>()
        assertEquals("Task 1 updated", updated.title)
        assertTrue(updated.completed)
    }

    @Test
    fun putTaskShouldReturn404ForMissingTask() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        val response = client.put("/api/tasks/999") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Updated"}""")
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun deleteTaskShouldReturnNoContent() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        val created = client.post("/api/tasks") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"title":"Task 1","description":"Desc"}""")
        }.body<TaskResponse>()

        val response = client.delete("/api/tasks/${created.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
    }

    @Test
    fun getTaskShouldReturn400ForInvalidId() = testApplication {
        application {
            module(testConfig(), InMemoryUserRepository(), InMemoryTaskRepository())
        }

        val token = registerAndGetToken()

        val response = client.get("/api/tasks/abc") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val body = response.body<ErrorResponse>()
        assertEquals("Task id must be a valid number", body.message)
    }

    private suspend fun io.ktor.client.HttpClient.registerAndGetToken(): String {
        val response = post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"user","email":"unit@mail.com","password":"Password123"}""")
        }
        return response.body<AuthResponse>().token
    }
}
