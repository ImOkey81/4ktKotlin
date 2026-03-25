package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.config.AppConfig
import aeza.hostmaster.therdtask.server.data.DatabaseFactory
import aeza.hostmaster.therdtask.server.data.JdbcTaskRepository
import aeza.hostmaster.therdtask.server.data.JdbcUserRepository
import aeza.hostmaster.therdtask.server.exceptions.ConflictException
import aeza.hostmaster.therdtask.server.exceptions.NotFoundException
import aeza.hostmaster.therdtask.server.model.LoginRequest
import aeza.hostmaster.therdtask.server.model.RegisterRequest
import aeza.hostmaster.therdtask.server.model.TaskCreateRequest
import aeza.hostmaster.therdtask.server.model.TaskUpdateRequest
import aeza.hostmaster.therdtask.server.security.JwtService
import aeza.hostmaster.therdtask.server.service.AuthService
import aeza.hostmaster.therdtask.server.service.TaskService
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.UUID

class H2IntegrationTest {
    private lateinit var database: DatabaseFactory
    private lateinit var authService: AuthService
    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        val dbUrl = "jdbc:h2:mem:${UUID.randomUUID()};DB_CLOSE_DELAY=-1"
        val config = AppConfig(
            jwtSecret = "integration-secret",
            jwtIssuer = "integration-issuer",
            jwtAudience = "integration-audience",
            jwtRealm = "integration-realm",
            dbUrl = dbUrl,
            dbUser = "sa",
            dbPassword = "",
            allowAnyHostCors = true,
            corsHost = "localhost:3000"
        )

        database = DatabaseFactory(config.dbUrl, config.dbUser, config.dbPassword)
        val userRepo = JdbcUserRepository(database)
        val taskRepo = JdbcTaskRepository(database)
        authService = AuthService(userRepo, JwtService(config))
        taskService = TaskService(taskRepo)
    }

    @AfterEach
    fun tearDown() {
        database.dropAll()
    }

    @Test
    fun registerShouldPersistUserInH2() {
        val response = authService.register(RegisterRequest("intuser", "int1@mail.com", "Password123"))
        assertTrue(response.token.isNotBlank())
        assertEquals("int1@mail.com", response.email)
    }

    @Test
    fun registerDuplicateEmailShouldThrowConflict() {
        authService.register(RegisterRequest("intuser", "int2@mail.com", "Password123"))
        assertThrows(ConflictException::class.java) {
            authService.register(RegisterRequest("intuser2", "int2@mail.com", "Password123"))
        }
    }

    @Test
    fun createAndGetTaskShouldWorkWithH2() {
        val auth = authService.register(RegisterRequest("intuser", "int3@mail.com", "Password123"))
        val created = taskService.createTask(auth.userId, TaskCreateRequest("Task", "Desc"))

        val fetched = taskService.getTask(auth.userId, created.id)
        assertEquals("Task", fetched.title)
    }

    @Test
    fun updateTaskShouldPersistChangesInH2() {
        val auth = authService.register(RegisterRequest("intuser", "int4@mail.com", "Password123"))
        val created = taskService.createTask(auth.userId, TaskCreateRequest("Task", null))

        val updated = taskService.updateTask(auth.userId, created.id, TaskUpdateRequest(completed = true))
        assertTrue(updated.completed)
    }

    @Test
    fun deleteTaskShouldRemoveTaskInH2() {
        val auth = authService.register(RegisterRequest("intuser", "int5@mail.com", "Password123"))
        val created = taskService.createTask(auth.userId, TaskCreateRequest("Task", null))

        taskService.deleteTask(auth.userId, created.id)

        assertThrows(NotFoundException::class.java) {
            taskService.getTask(auth.userId, created.id)
        }
    }

    @Test
    fun loginShouldWorkWithPersistedUserInH2() {
        authService.register(RegisterRequest("intuser", "int6@mail.com", "Password123"))
        val login = authService.login(LoginRequest("int6@mail.com", "Password123"))
        assertTrue(login.token.isNotBlank())
    }
}
