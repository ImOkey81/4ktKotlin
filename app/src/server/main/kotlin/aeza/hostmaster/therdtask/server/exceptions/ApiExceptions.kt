package aeza.hostmaster.therdtask.server.exceptions

import io.ktor.http.HttpStatusCode

open class ApiException(message: String, val status: HttpStatusCode) : RuntimeException(message)

class ValidationException(message: String) : ApiException(message, HttpStatusCode.BadRequest)

class UnauthorizedException(message: String) : ApiException(message, HttpStatusCode.Unauthorized)

class ConflictException(message: String) : ApiException(message, HttpStatusCode.Conflict)

class NotFoundException(message: String) : ApiException(message, HttpStatusCode.NotFound)
