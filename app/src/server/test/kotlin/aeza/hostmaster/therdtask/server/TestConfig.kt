package aeza.hostmaster.therdtask.server

import aeza.hostmaster.therdtask.server.config.AppConfig

fun testConfig(): AppConfig {
    return AppConfig(
        jwtSecret = "test-secret",
        jwtIssuer = "test-issuer",
        jwtAudience = "test-audience",
        jwtRealm = "test-realm",
        dbUrl = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        dbUser = "sa",
        dbPassword = "",
        allowAnyHostCors = true,
        corsHost = "localhost:3000"
    )
}
