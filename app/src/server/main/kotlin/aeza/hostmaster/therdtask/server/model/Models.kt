package aeza.hostmaster.therdtask.server.model

data class User(
    val id: Long,
    val username: String,
    val email: String,
    val passwordHash: String
)

data class Task(
    val id: Long,
    val userId: Long,
    val title: String,
    val description: String?,
    val completed: Boolean,
    val categoryId: Long?
)

data class Category(
    val id: Long,
    val userId: Long,
    val name: String
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val userId: Long,
    val email: String
)

data class TaskCreateRequest(
    val title: String,
    val description: String?,
    val categoryId: Long? = null
)

data class TaskUpdateRequest(
    val title: String? = null,
    val description: String? = null,
    val completed: Boolean? = null,
    val categoryId: Long? = null
)

data class TaskResponse(
    val id: Long,
    val title: String,
    val description: String?,
    val completed: Boolean,
    val categoryId: Long?
)

data class CategoryCreateRequest(
    val name: String
)

data class CategoryUpdateRequest(
    val name: String
)

data class CategoryResponse(
    val id: Long,
    val name: String
)

data class ErrorResponse(
    val message: String
)
