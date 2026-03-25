package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.data.CategoryRepository
import aeza.hostmaster.therdtask.server.data.TaskRepository
import aeza.hostmaster.therdtask.server.data.UserRepository
import aeza.hostmaster.therdtask.server.model.Category
import aeza.hostmaster.therdtask.server.model.Task
import aeza.hostmaster.therdtask.server.model.TaskCreateRequest
import aeza.hostmaster.therdtask.server.model.TaskUpdateRequest
import aeza.hostmaster.therdtask.server.model.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryUserRepository : UserRepository {
    private val users = ConcurrentHashMap<Long, User>()
    private val idSequence = AtomicLong(1)

    override fun create(username: String, email: String, passwordHash: String): User {
        val id = idSequence.getAndIncrement()
        val user = User(id, username, email, passwordHash)
        users[id] = user
        return user
    }

    override fun findByEmail(email: String): User? {
        return users.values.firstOrNull { it.email.equals(email, ignoreCase = true) }
    }

    override fun findById(id: Long): User? = users[id]

    override fun existsByEmail(email: String): Boolean = findByEmail(email) != null
}

class InMemoryTaskRepository : TaskRepository {
    private val tasks = ConcurrentHashMap<Long, Task>()
    private val idSequence = AtomicLong(1)

    override fun create(userId: Long, request: TaskCreateRequest): Task {
        val id = idSequence.getAndIncrement()
        val task = Task(id, userId, request.title, request.description, completed = false, categoryId = request.categoryId)
        tasks[id] = task
        return task
    }

    override fun getAllByUserId(userId: Long): List<Task> {
        return tasks.values
            .filter { it.userId == userId }
            .sortedBy { it.id }
    }

    override fun findByIdForUser(taskId: Long, userId: Long): Task? {
        val task = tasks[taskId] ?: return null
        return if (task.userId == userId) task else null
    }

    override fun update(taskId: Long, userId: Long, updateRequest: TaskUpdateRequest): Task? {
        val existing = findByIdForUser(taskId, userId) ?: return null
        val updated = existing.copy(
            title = updateRequest.title ?: existing.title,
            description = updateRequest.description ?: existing.description,
            completed = updateRequest.completed ?: existing.completed,
            categoryId = updateRequest.categoryId ?: existing.categoryId
        )
        tasks[taskId] = updated
        return updated
    }

    override fun delete(taskId: Long, userId: Long): Boolean {
        val existing = findByIdForUser(taskId, userId) ?: return false
        return tasks.remove(existing.id) != null
    }
}

class InMemoryCategoryRepository : CategoryRepository {
    private val categories = ConcurrentHashMap<Long, Category>()
    private val idSequence = AtomicLong(1)

    override fun create(userId: Long, name: String): Category {
        val id = idSequence.getAndIncrement()
        val category = Category(id, userId, name)
        categories[id] = category
        return category
    }

    override fun getAllByUserId(userId: Long): List<Category> {
        return categories.values.filter { it.userId == userId }.sortedBy { it.id }
    }

    override fun findByIdForUser(categoryId: Long, userId: Long): Category? {
        val category = categories[categoryId] ?: return null
        return if (category.userId == userId) category else null
    }

    override fun update(categoryId: Long, userId: Long, name: String): Category? {
        val existing = findByIdForUser(categoryId, userId) ?: return null
        val updated = existing.copy(name = name)
        categories[categoryId] = updated
        return updated
    }

    override fun delete(categoryId: Long, userId: Long): Boolean {
        val existing = findByIdForUser(categoryId, userId) ?: return false
        return categories.remove(existing.id) != null
    }
}
