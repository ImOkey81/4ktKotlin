package aeza.hostmaster.therdtask.server.routing

import aeza.hostmaster.therdtask.server.model.LoginRequest
import aeza.hostmaster.therdtask.server.model.RegisterRequest
import aeza.hostmaster.therdtask.server.model.CategoryCreateRequest
import aeza.hostmaster.therdtask.server.model.CategoryUpdateRequest
import aeza.hostmaster.therdtask.server.model.TaskCreateRequest
import aeza.hostmaster.therdtask.server.model.TaskUpdateRequest
import aeza.hostmaster.therdtask.server.service.AuthService
import aeza.hostmaster.therdtask.server.service.CategoryService
import aeza.hostmaster.therdtask.server.service.TaskService
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.principal
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.registerRoutes(
    authService: AuthService,
    taskService: TaskService,
    categoryService: CategoryService
) {
    get("/health") {
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    route("/api/auth") {
        post("/register") {
            val request = call.receive<RegisterRequest>()
            val response = authService.register(request)
            call.respond(HttpStatusCode.Created, response)
        }

        post("/login") {
            val request = call.receive<LoginRequest>()
            val response = authService.login(request)
            call.respond(HttpStatusCode.OK, response)
        }
    }

    authenticate("auth-jwt") {
        route("/api/categories") {
            get {
                call.respond(categoryService.getCategories(call.userId()))
            }

            get("/{id}") {
                val categoryId = call.pathId("Category")
                call.respond(categoryService.getCategory(call.userId(), categoryId))
            }

            post {
                val request = call.receive<CategoryCreateRequest>()
                val category = categoryService.createCategory(call.userId(), request)
                call.respond(HttpStatusCode.Created, category)
            }

            put("/{id}") {
                val request = call.receive<CategoryUpdateRequest>()
                val categoryId = call.pathId("Category")
                val updated = categoryService.updateCategory(call.userId(), categoryId, request)
                call.respond(HttpStatusCode.OK, updated)
            }

            delete("/{id}") {
                val categoryId = call.pathId("Category")
                categoryService.deleteCategory(call.userId(), categoryId)
                call.respond(HttpStatusCode.NoContent)
            }
        }

        route("/api/tasks") {
            get {
                call.respond(taskService.getTasks(call.userId()))
            }

            get("/{id}") {
                val taskId = call.pathId("Task")
                call.respond(taskService.getTask(call.userId(), taskId))
            }

            post {
                val request = call.receive<TaskCreateRequest>()
                val task = taskService.createTask(call.userId(), request)
                call.respond(HttpStatusCode.Created, task)
            }

            put("/{id}") {
                val request = call.receive<TaskUpdateRequest>()
                val taskId = call.pathId("Task")
                val updated = taskService.updateTask(call.userId(), taskId, request)
                call.respond(HttpStatusCode.OK, updated)
            }

            delete("/{id}") {
                val taskId = call.pathId("Task")
                taskService.deleteTask(call.userId(), taskId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.userId(): Long {
    val principal = principal<JWTPrincipal>()
    return principal?.payload?.getClaim("userId")?.asLong()
        ?: throw IllegalStateException("JWT does not contain userId")
}

private fun io.ktor.server.application.ApplicationCall.pathId(entityName: String): Long {
    val raw = parameters["id"] ?: throw IllegalArgumentException("$entityName id is required")
    return raw.toLongOrNull() ?: throw IllegalArgumentException("$entityName id must be a valid number")
}
