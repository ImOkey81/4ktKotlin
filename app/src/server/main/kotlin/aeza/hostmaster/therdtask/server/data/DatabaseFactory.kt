package aeza.hostmaster.therdtask.server.data

import org.h2.jdbcx.JdbcDataSource
import java.sql.Connection
import javax.sql.DataSource

class DatabaseFactory(
    dbUrl: String,
    dbUser: String,
    dbPassword: String
) {
    private val dataSource: DataSource = JdbcDataSource().apply {
        setURL(dbUrl)
        user = dbUser
        password = dbPassword
    }

    init {
        createTables()
    }

    fun connection(): Connection = dataSource.connection

    private fun createTables() {
        connection().use { connection ->
            connection.createStatement().use { statement ->
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id IDENTITY PRIMARY KEY,
                        username VARCHAR(64) NOT NULL,
                        email VARCHAR(255) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL
                    )
                    """.trimIndent()
                )
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id IDENTITY PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        name VARCHAR(128) NOT NULL,
                        CONSTRAINT fk_category_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        CONSTRAINT uq_category_name_per_user UNIQUE(user_id, name)
                    )
                    """.trimIndent()
                )
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id IDENTITY PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        title VARCHAR(255) NOT NULL,
                        description VARCHAR(1024),
                        completed BOOLEAN NOT NULL DEFAULT FALSE,
                        category_id BIGINT,
                        CONSTRAINT fk_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        CONSTRAINT fk_task_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }

    fun dropAll() {
        connection().use { connection ->
            connection.createStatement().use { statement ->
                statement.execute("DROP ALL OBJECTS")
            }
        }
    }
}
