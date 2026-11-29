package com.rostis.lick.config

import io.ktor.server.config.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

/** Все настройки сервера. Приходят снаружи через application.yaml и переменные окружения (раздел 12). */
data class AppConfig(val db: DbConfig, val jwt: JwtConfig) {
    companion object {
        fun load(config: ApplicationConfig) = AppConfig(
            db = DbConfig(
                url = config.property("db.url").getString(),
                user = config.property("db.user").getString(),
                password = config.property("db.password").getString(),
            ),
            jwt = JwtConfig(
                secret = config.property("jwt.secret").getString(),
                issuer = config.property("jwt.issuer").getString(),
                accessTtl = config.property("jwt.accessTtlMinutes").getString().toInt().minutes,
                refreshTtl = config.property("jwt.refreshTtlDays").getString().toInt().days,
            ),
        )
    }
}

data class DbConfig(val url: String, val user: String, val password: String)

data class JwtConfig(
    val secret: String,
    val issuer: String,
    val accessTtl: Duration,
    val refreshTtl: Duration,
) {
    init {
        // HMAC-SHA256 с коротким ключом подбирается перебором
        require(secret.toByteArray().size >= 32) { "jwt.secret must be at least 32 bytes" }
        // Забыли задать JWT_SECRET на проде — лучше не стартовать, чем подписывать токены известным ключом
        require(!(issuer.endsWith("prod") && secret == DEV_SECRET)) { "JWT_SECRET is not set for $issuer" }
        require(accessTtl.isPositive() && refreshTtl > accessTtl) { "bad jwt TTLs" }
    }

    companion object {
        /** Дефолт из application.yaml. Нарочно выглядит страшно. */
        const val DEV_SECRET = "dev-secret-do-not-use-in-prod-0000"
    }

    override fun toString() = "JwtConfig(issuer=$issuer, accessTtl=$accessTtl, refreshTtl=$refreshTtl)"   // секрет не в логи
}
