package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.config.AppConfig
import aeza.hostmaster.therdtask.server.data.DatabaseFactory
import aeza.hostmaster.therdtask.server.data.CategoryRepository
import aeza.hostmaster.therdtask.server.data.JdbcCategoryRepository
import aeza.hostmaster.therdtask.server.data.JdbcTaskRepository
import aeza.hostmaster.therdtask.server.data.JdbcUserRepository
import aeza.hostmaster.therdtask.server.data.TaskRepository
import aeza.hostmaster.therdtask.server.data.UserRepository
import aeza.hostmaster.therdtask.server.exceptions.ApiException
import aeza.hostmaster.therdtask.server.model.ErrorResponse
import aeza.hostmaster.therdtask.server.routing.registerRoutes
import aeza.hostmaster.therdtask.server.security.JwtService
import aeza.hostmaster.therdtask.server.service.AuthService
import aeza.hostmaster.therdtask.server.service.CategoryService
import aeza.hostmaster.therdtask.server.service.TaskService
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.jackson.jackson
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import java.sql.SQLIntegrityConstraintViolationException
import java.sql.SQLException
import com.fasterxml.jackson.core.JsonParseException
import com.fasterxml.jackson.databind.exc.MismatchedInputException

fun main() {
    val config = AppConfig.fromEnv()
    val port = System.getenv("PORT")?.toIntOrNull() ?: 18080
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module(config)
    }.start(wait = true)
}

fun Application.module(
    config: AppConfig = AppConfig.fromEnv(),
    userRepository: UserRepository? = null,
    taskRepository: TaskRepository? = null,
    categoryRepository: CategoryRepository? = null
) {
    val database = if (userRepository == null || taskRepository == null || categoryRepository == null) {
        DatabaseFactory(config.dbUrl, config.dbUser, config.dbPassword)
    } else {
        null
    }

    val userRepo = userRepository ?: JdbcUserRepository(database!!)
    val taskRepo = taskRepository ?: JdbcTaskRepository(database!!)
    val categoryRepo = categoryRepository ?: JdbcCategoryRepository(database!!)
    val jwtService = JwtService(config)

    val authService = AuthService(userRepo, jwtService)
    val taskService = TaskService(taskRepo)
    val categoryService = CategoryService(categoryRepo)

    install(ContentNegotiation) {
        jackson {
            registerKotlinModule()
        }
    }

    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowCredentials = true
        if (config.allowAnyHostCors) {
            anyHost()
        } else {
            allowHost(config.corsHost, schemes = listOf("http", "https"))
        }
    }

    install(Authentication) {
        jwt("auth-jwt") {
            realm = config.jwtRealm
            verifier(jwtService.verifier())
            validate { credential ->
                val userId = credential.payload.getClaim("userId").asLong()
                val email = credential.payload.getClaim("email").asString()
                if (userId != null && !email.isNullOrBlank()) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Token is missing or invalid"))
            }
        }
    }

    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(cause.status, ErrorResponse(cause.message ?: "Unknown error"))
        }

        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Invalid request"))
        }

        exception<BadRequestException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Malformed JSON"))
        }

        exception<JsonParseException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Malformed JSON"))
        }

        exception<MismatchedInputException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Invalid JSON body"))
        }

        exception<SQLIntegrityConstraintViolationException> { call, cause ->
            call.respond(HttpStatusCode.Conflict, ErrorResponse(cause.message ?: "Database constraint violation"))
        }

        exception<SQLException> { call, cause ->
            this@module.environment.log.error("Database error for ${call.request.path()}", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Database error"))
        }

        exception<Throwable> { call, cause ->
            this@module.environment.log.error("Unhandled exception for ${call.request.path()}", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Internal server error"))
        }
    }

    routing {
        registerRoutes(authService, taskService, categoryService)
    }
}
