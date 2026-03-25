package aeza.hostmaster.therdtask.data.model

data class RegisterRequestDto(
    val username: String,
    val email: String,
    val password: String
)

data class LoginRequestDto(
    val email: String,
    val password: String
)

data class AuthResponseDto(
    val token: String,
    val userId: Long,
    val email: String
)

data class TaskDto(
    val id: Long,
    val title: String,
    val description: String?,
    val completed: Boolean,
    val categoryId: Long?
)

data class TaskCreateRequestDto(
    val title: String,
    val description: String?,
    val categoryId: Long? = null
)

data class TaskUpdateRequestDto(
    val title: String? = null,
    val description: String? = null,
    val completed: Boolean? = null,
    val categoryId: Long? = null
)

data class ErrorResponseDto(
    val message: String
)
