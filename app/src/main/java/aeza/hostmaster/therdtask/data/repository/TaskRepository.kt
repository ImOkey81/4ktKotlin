package aeza.hostmaster.therdtask.data.repository

import aeza.hostmaster.therdtask.data.model.ErrorResponseDto
import aeza.hostmaster.therdtask.data.model.TaskCreateRequestDto
import aeza.hostmaster.therdtask.data.model.TaskDto
import aeza.hostmaster.therdtask.data.model.TaskUpdateRequestDto
import aeza.hostmaster.therdtask.data.network.ApiClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode

class TaskRepository(private val apiClient: ApiClient) {
    suspend fun getTasks(): List<TaskDto> {
        val response = apiClient.httpClient.get("/api/tasks") {
            apiClient.applyAuth(this)
        }
        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }
        return response.body()
    }

    suspend fun getTask(taskId: Long): TaskDto {
        val response = apiClient.httpClient.get("/api/tasks/$taskId") {
            apiClient.applyAuth(this)
        }
        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }
        return response.body()
    }

    suspend fun createTask(title: String, description: String): TaskDto {
        val response = apiClient.httpClient.post("/api/tasks") {
            apiClient.applyAuth(this)
            setBody(TaskCreateRequestDto(title = title, description = description.ifBlank { null }))
        }
        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }
        return response.body()
    }

    suspend fun updateTask(taskId: Long, title: String, description: String, completed: Boolean): TaskDto {
        val response = apiClient.httpClient.put("/api/tasks/$taskId") {
            apiClient.applyAuth(this)
            setBody(
                TaskUpdateRequestDto(
                    title = title,
                    description = description.ifBlank { null },
                    completed = completed
                )
            )
        }
        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }
        return response.body()
    }

    suspend fun deleteTask(taskId: Long) {
        val response = apiClient.httpClient.delete("/api/tasks/$taskId") {
            apiClient.applyAuth(this)
        }
        if (!response.status.isSuccessful()) {
            throw ApiException(response.status.value, response.errorMessage())
        }
    }
}

private suspend fun io.ktor.client.statement.HttpResponse.errorMessage(): String {
    return try {
        body<ErrorResponseDto>().message
    } catch (_: Throwable) {
        when (status) {
            HttpStatusCode.Unauthorized -> "Сессия истекла. Войдите снова."
            HttpStatusCode.NotFound -> "Задача не найдена."
            else -> "Ошибка сервера (${status.value})"
        }
    }
}

private fun io.ktor.http.HttpStatusCode.isSuccessful(): Boolean {
    return value in 200..299
}
