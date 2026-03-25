package aeza.hostmaster.therdtask.server.service

import aeza.hostmaster.therdtask.server.data.UserRepository
import aeza.hostmaster.therdtask.server.exceptions.ConflictException
import aeza.hostmaster.therdtask.server.exceptions.UnauthorizedException
import aeza.hostmaster.therdtask.server.exceptions.ValidationException
import aeza.hostmaster.therdtask.server.model.AuthResponse
import aeza.hostmaster.therdtask.server.model.LoginRequest
import aeza.hostmaster.therdtask.server.model.RegisterRequest
import aeza.hostmaster.therdtask.server.security.JwtService
import org.mindrot.jbcrypt.BCrypt
import java.sql.SQLIntegrityConstraintViolationException
import java.sql.SQLException

class AuthService(
    private val userRepository: UserRepository,
    private val jwtService: JwtService
) {
    fun register(request: RegisterRequest): AuthResponse {
        val username = request.username.trim()
        val email = request.email.trim().lowercase()
        val password = request.password

        validateUsername(username)
        validateEmail(email)
        validatePassword(password)

        if (userRepository.existsByEmail(email)) {
            throw ConflictException("User with email '$email' already exists")
        }

        val hash = BCrypt.hashpw(password, BCrypt.gensalt())
        val user = try {
            userRepository.create(username, email, hash)
        } catch (_: SQLIntegrityConstraintViolationException) {
            throw ConflictException("User with email '$email' already exists")
        } catch (e: SQLException) {
            // H2 duplicate key state
            if (e.sqlState == "23505") {
                throw ConflictException("User with email '$email' already exists")
            }
            throw e
        }
        val token = jwtService.createToken(user)
        return AuthResponse(token = token, userId = user.id, email = user.email)
    }

    fun login(request: LoginRequest): AuthResponse {
        val email = request.email.trim().lowercase()
        val password = request.password

        if (email.isBlank() || password.isBlank()) {
            throw ValidationException("Email and password are required")
        }

        val user = userRepository.findByEmail(email)
            ?: throw UnauthorizedException("Invalid credentials")

        if (!BCrypt.checkpw(password, user.passwordHash)) {
            throw UnauthorizedException("Invalid credentials")
        }

        val token = jwtService.createToken(user)
        return AuthResponse(token = token, userId = user.id, email = user.email)
    }

    private fun validateUsername(username: String) {
        if (username.length !in 3..64) {
            throw ValidationException("Username must be between 3 and 64 characters")
        }
    }

    private fun validateEmail(email: String) {
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")
        if (!emailRegex.matches(email)) {
            throw ValidationException("Invalid email format")
        }
    }

    private fun validatePassword(password: String) {
        if (password.length < 8) {
            throw ValidationException("Password must be at least 8 characters")
        }
    }
}
