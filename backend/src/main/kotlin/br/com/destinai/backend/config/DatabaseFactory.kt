package br.com.destinai.backend.config

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.io.File
import javax.sql.DataSource

data class BackendEnvConfig(
    val port: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080,
    val databaseUrlPooled: String = System.getenv("DATABASE_URL")
        ?: "jdbc:postgresql://localhost:5432/destinai?currentSchema=app&prepareThreshold=0",
    val databaseUrlDirect: String = System.getenv("DATABASE_URL_DIRECT")
        ?: "jdbc:postgresql://localhost:5432/destinai?currentSchema=app",
    val dbUser: String = System.getenv("DB_USER") ?: "destinai_migrator",
    val dbPassword: String = System.getenv("DB_PASSWORD") ?: "destinai_dev_password",
    val redisHost: String = System.getenv("REDIS_HOST") ?: "localhost",
    val redisPort: Int = System.getenv("REDIS_PORT")?.toIntOrNull() ?: 6379,
    val jwtSecret: String = System.getenv("JWT_SECRET") ?: "destinai-super-secret-jwt-key-production-256",
    val jwtIssuer: String = System.getenv("JWT_ISSUER") ?: "https://api.destinai.com.br",
    val jwtAudience: String = System.getenv("JWT_AUDIENCE") ?: "destinai-mobile-app",
    val googleMapsServerKey: String = System.getenv("GOOGLE_MAPS_SERVER_KEY") ?: ""
)

object DatabaseFactory {
    lateinit var dataSource: HikariDataSource
        private set

    fun init(config: BackendEnvConfig, migrationsPath: String = "../db/migrations"): DataSource {
        val migrationsDir = File(migrationsPath).let {
            if (it.exists()) it.absolutePath else File("db/migrations").absolutePath
        }

        Flyway.configure()
            .dataSource(config.databaseUrlDirect, config.dbUser, config.dbPassword)
            .schemas("app")
            .defaultSchema("app")
            .locations("filesystem:$migrationsDir")
            .baselineOnMigrate(true)
            .baselineVersion("6")
            .load()
            .migrate()

        val hikariConfig = HikariConfig().apply {
            jdbcUrl = config.databaseUrlPooled
            username = config.dbUser
            password = config.dbPassword
            driverClassName = "org.postgresql.Driver"
            maximumPoolSize = 10
            minimumIdle = 1
            connectionTimeout = 15000
            idleTimeout = 60000
            maxLifetime = 300000
            addDataSourceProperty("prepareThreshold", "0")
            addDataSourceProperty("ApplicationName", "destinai-ktor-api")
        }

        dataSource = HikariDataSource(hikariConfig)
        return dataSource
    }
}
