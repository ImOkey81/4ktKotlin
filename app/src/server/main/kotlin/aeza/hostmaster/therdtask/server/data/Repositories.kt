package aeza.hostmaster.therdtask.server.data

import aeza.hostmaster.therdtask.server.model.Task
import aeza.hostmaster.therdtask.server.model.TaskCreateRequest
import aeza.hostmaster.therdtask.server.model.TaskUpdateRequest
import aeza.hostmaster.therdtask.server.model.User
import aeza.hostmaster.therdtask.server.model.Category
import java.sql.Connection

interface UserRepository {
    fun create(username: String, email: String, passwordHash: String): User
    fun findByEmail(email: String): User?
    fun findById(id: Long): User?
    fun existsByEmail(email: String): Boolean
}

interface TaskRepository {
    fun create(userId: Long, request: TaskCreateRequest): Task
    fun getAllByUserId(userId: Long): List<Task>
    fun findByIdForUser(taskId: Long, userId: Long): Task?
    fun update(taskId: Long, userId: Long, updateRequest: TaskUpdateRequest): Task?
    fun delete(taskId: Long, userId: Long): Boolean
}

interface CategoryRepository {
    fun create(userId: Long, name: String): Category
    fun getAllByUserId(userId: Long): List<Category>
    fun findByIdForUser(categoryId: Long, userId: Long): Category?
    fun update(categoryId: Long, userId: Long, name: String): Category?
    fun delete(categoryId: Long, userId: Long): Boolean
}

class JdbcUserRepository(private val db: DatabaseFactory) : UserRepository {
    override fun create(username: String, email: String, passwordHash: String): User {
        db.connection().use { connection ->
            val statement = connection.prepareStatement(
                "INSERT INTO users(username, email, password_hash) VALUES (?, ?, ?)",
                arrayOf("id")
            )
            statement.use {
                it.setString(1, username)
                it.setString(2, email)
                it.setString(3, passwordHash)
                it.executeUpdate()
                it.generatedKeys.use { keys ->
                    keys.next()
                    val id = keys.getLong(1)
                    return User(id, username, email, passwordHash)
                }
            }
        }
    }

    override fun findByEmail(email: String): User? {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM users WHERE email = ?")
            statement.use {
                it.setString(1, email)
                it.executeQuery().use { rs ->
                    if (!rs.next()) return null
                    return rs.toUser()
                }
            }
        }
    }

    override fun findById(id: Long): User? {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM users WHERE id = ?")
            statement.use {
                it.setLong(1, id)
                it.executeQuery().use { rs ->
                    if (!rs.next()) return null
                    return rs.toUser()
                }
            }
        }
    }

    override fun existsByEmail(email: String): Boolean = findByEmail(email) != null
}

class JdbcTaskRepository(private val db: DatabaseFactory) : TaskRepository {
    override fun create(userId: Long, request: TaskCreateRequest): Task {
        db.connection().use { connection ->
            val statement = connection.prepareStatement(
                "INSERT INTO tasks(user_id, title, description, completed, category_id) VALUES (?, ?, ?, ?, ?)",
                arrayOf("id")
            )
            statement.use {
                it.setLong(1, userId)
                it.setString(2, request.title)
                it.setString(3, request.description)
                it.setBoolean(4, false)
                if (request.categoryId != null) {
                    it.setLong(5, request.categoryId)
                } else {
                    it.setNull(5, java.sql.Types.BIGINT)
                }
                it.executeUpdate()
                it.generatedKeys.use { keys ->
                    keys.next()
                    val id = keys.getLong(1)
                    return Task(id, userId, request.title, request.description, false, request.categoryId)
                }
            }
        }
    }

    override fun getAllByUserId(userId: Long): List<Task> {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM tasks WHERE user_id = ? ORDER BY id")
            statement.use {
                it.setLong(1, userId)
                it.executeQuery().use { rs ->
                    val result = mutableListOf<Task>()
                    while (rs.next()) {
                        result.add(rs.toTask())
                    }
                    return result
                }
            }
        }
    }

    override fun findByIdForUser(taskId: Long, userId: Long): Task? {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM tasks WHERE id = ? AND user_id = ?")
            statement.use {
                it.setLong(1, taskId)
                it.setLong(2, userId)
                it.executeQuery().use { rs ->
                    if (!rs.next()) return null
                    return rs.toTask()
                }
            }
        }
    }

    override fun update(taskId: Long, userId: Long, updateRequest: TaskUpdateRequest): Task? {
        db.connection().use { connection ->
            val existing = findByIdForUser(taskId, userId) ?: return null
            val updatedTitle = updateRequest.title ?: existing.title
            val updatedDescription = updateRequest.description ?: existing.description
            val updatedCompleted = updateRequest.completed ?: existing.completed
            val updatedCategoryId = updateRequest.categoryId ?: existing.categoryId

            val statement = connection.prepareStatement(
                "UPDATE tasks SET title = ?, description = ?, completed = ?, category_id = ? WHERE id = ? AND user_id = ?"
            )
            statement.use {
                it.setString(1, updatedTitle)
                it.setString(2, updatedDescription)
                it.setBoolean(3, updatedCompleted)
                if (updatedCategoryId != null) {
                    it.setLong(4, updatedCategoryId)
                } else {
                    it.setNull(4, java.sql.Types.BIGINT)
                }
                it.setLong(5, taskId)
                it.setLong(6, userId)
                it.executeUpdate()
            }
            return Task(taskId, userId, updatedTitle, updatedDescription, updatedCompleted, updatedCategoryId)
        }
    }

    override fun delete(taskId: Long, userId: Long): Boolean {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("DELETE FROM tasks WHERE id = ? AND user_id = ?")
            statement.use {
                it.setLong(1, taskId)
                it.setLong(2, userId)
                return it.executeUpdate() > 0
            }
        }
    }
}

class JdbcCategoryRepository(private val db: DatabaseFactory) : CategoryRepository {
    override fun create(userId: Long, name: String): Category {
        db.connection().use { connection ->
            val statement = connection.prepareStatement(
                "INSERT INTO categories(user_id, name) VALUES (?, ?)",
                arrayOf("id")
            )
            statement.use {
                it.setLong(1, userId)
                it.setString(2, name)
                it.executeUpdate()
                it.generatedKeys.use { keys ->
                    keys.next()
                    val id = keys.getLong(1)
                    return Category(id, userId, name)
                }
            }
        }
    }

    override fun getAllByUserId(userId: Long): List<Category> {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM categories WHERE user_id = ? ORDER BY id")
            statement.use {
                it.setLong(1, userId)
                it.executeQuery().use { rs ->
                    val result = mutableListOf<Category>()
                    while (rs.next()) {
                        result.add(rs.toCategory())
                    }
                    return result
                }
            }
        }
    }

    override fun findByIdForUser(categoryId: Long, userId: Long): Category? {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("SELECT * FROM categories WHERE id = ? AND user_id = ?")
            statement.use {
                it.setLong(1, categoryId)
                it.setLong(2, userId)
                it.executeQuery().use { rs ->
                    if (!rs.next()) return null
                    return rs.toCategory()
                }
            }
        }
    }

    override fun update(categoryId: Long, userId: Long, name: String): Category? {
        db.connection().use { connection ->
            val existing = findByIdForUser(categoryId, userId) ?: return null
            val statement = connection.prepareStatement(
                "UPDATE categories SET name = ? WHERE id = ? AND user_id = ?"
            )
            statement.use {
                it.setString(1, name)
                it.setLong(2, categoryId)
                it.setLong(3, userId)
                it.executeUpdate()
            }
            return existing.copy(name = name)
        }
    }

    override fun delete(categoryId: Long, userId: Long): Boolean {
        db.connection().use { connection ->
            val statement = connection.prepareStatement("DELETE FROM categories WHERE id = ? AND user_id = ?")
            statement.use {
                it.setLong(1, categoryId)
                it.setLong(2, userId)
                return it.executeUpdate() > 0
            }
        }
    }
}

private fun java.sql.ResultSet.toUser(): User {
    return User(
        id = getLong("id"),
        username = getString("username"),
        email = getString("email"),
        passwordHash = getString("password_hash")
    )
}

private fun java.sql.ResultSet.toTask(): Task {
    return Task(
        id = getLong("id"),
        userId = getLong("user_id"),
        title = getString("title"),
        description = getString("description"),
        completed = getBoolean("completed"),
        categoryId = getLong("category_id").let { if (wasNull()) null else it }
    )
}

private fun java.sql.ResultSet.toCategory(): Category {
    return Category(
        id = getLong("id"),
        userId = getLong("user_id"),
        name = getString("name")
    )
}
