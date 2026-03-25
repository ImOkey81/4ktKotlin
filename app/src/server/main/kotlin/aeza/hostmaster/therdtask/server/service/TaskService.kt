package aeza.hostmaster.therdtask.server.service

import aeza.hostmaster.therdtask.server.data.TaskRepository
import aeza.hostmaster.therdtask.server.exceptions.NotFoundException
import aeza.hostmaster.therdtask.server.exceptions.ValidationException
import aeza.hostmaster.therdtask.server.model.TaskCreateRequest
import aeza.hostmaster.therdtask.server.model.TaskResponse
import aeza.hostmaster.therdtask.server.model.TaskUpdateRequest

class TaskService(private val taskRepository: TaskRepository) {
    fun getTasks(userId: Long): List<TaskResponse> {
        return taskRepository.getAllByUserId(userId).map { it.toResponse() }
    }

    fun getTask(userId: Long, taskId: Long): TaskResponse {
        val task = taskRepository.findByIdForUser(taskId, userId)
            ?: throw NotFoundException("Task with id $taskId not found")
        return task.toResponse()
    }

    fun createTask(userId: Long, request: TaskCreateRequest): TaskResponse {
        val title = request.title.trim()
        if (title.isBlank()) {
            throw ValidationException("Task title cannot be empty")
        }
        val created = taskRepository.create(
            userId,
            TaskCreateRequest(
                title = title,
                description = request.description,
                categoryId = request.categoryId
            )
        )
        return created.toResponse()
    }

    fun updateTask(userId: Long, taskId: Long, request: TaskUpdateRequest): TaskResponse {
        if (request.title == null && request.description == null && request.completed == null) {
            throw ValidationException("At least one field should be provided for update")
        }

        request.title?.let {
            if (it.trim().isBlank()) {
                throw ValidationException("Task title cannot be empty")
            }
        }

        val normalized = request.copy(title = request.title?.trim())
        val updated = taskRepository.update(taskId, userId, normalized)
            ?: throw NotFoundException("Task with id $taskId not found")

        return updated.toResponse()
    }

    fun deleteTask(userId: Long, taskId: Long) {
        val deleted = taskRepository.delete(taskId, userId)
        if (!deleted) {
            throw NotFoundException("Task with id $taskId not found")
        }
    }
}

private fun aeza.hostmaster.therdtask.server.model.Task.toResponse(): TaskResponse {
    return TaskResponse(
        id = id,
        title = title,
        description = description,
        completed = completed,
        categoryId = categoryId
    )
}
