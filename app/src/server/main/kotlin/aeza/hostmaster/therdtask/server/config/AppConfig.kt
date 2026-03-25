package aeza.hostmaster.therdtask.server.config

data class AppConfig(
    val jwtSecret: String,
    val jwtIssuer: String,
    val jwtAudience: String,
    val jwtRealm: String,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val allowAnyHostCors: Boolean,
    val corsHost: String
) {
    companion object {
        fun fromEnv(env: Map<String, String> = System.getenv()): AppConfig {
            return AppConfig(
                jwtSecret = env["JWT_SECRET"] ?: "dev-secret-change-me",
                jwtIssuer = env["JWT_ISSUER"] ?: "therdtask",
                jwtAudience = env["JWT_AUDIENCE"] ?: "therdtask-users",
                jwtRealm = env["JWT_REALM"] ?: "Access to protected routes",
                dbUrl = env["DB_URL"] ?: "jdbc:h2:mem:therdtask;DB_CLOSE_DELAY=-1",
                dbUser = env["DB_USER"] ?: "sa",
                dbPassword = env["DB_PASSWORD"] ?: "",
                allowAnyHostCors = env["CORS_ANY_HOST"]?.toBooleanStrictOrNull() ?: true,
                corsHost = env["CORS_HOST"] ?: "localhost:3000"
            )
        }
    }
}
