package aeza.hostmaster.therdtask.server.security

import aeza.hostmaster.therdtask.server.config.AppConfig
import aeza.hostmaster.therdtask.server.model.User
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.util.Date

class JwtService(private val config: AppConfig) {
    private val algorithm = Algorithm.HMAC256(config.jwtSecret)

    fun createToken(user: User): String {
        val expiresAt = Date(System.currentTimeMillis() + 1000L * 60L * 60L * 24L)
        return JWT.create()
            .withAudience(config.jwtAudience)
            .withIssuer(config.jwtIssuer)
            .withClaim("userId", user.id)
            .withClaim("email", user.email)
            .withExpiresAt(expiresAt)
            .sign(algorithm)
    }

    fun verifier() = JWT
        .require(algorithm)
        .withIssuer(config.jwtIssuer)
        .withAudience(config.jwtAudience)
        .build()
}
