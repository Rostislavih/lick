package com.rostis.lick

import com.rostis.lick.protocol.ErrorCodes
import com.rostis.lick.auth.AuthService
import com.rostis.lick.auth.PasswordHasher
import com.rostis.lick.auth.RefreshTokenRepository
import com.rostis.lick.auth.TokenService
import com.rostis.lick.auth.UserRepository
import com.rostis.lick.auth.authRoutes
import com.rostis.lick.auth.meRoutes
import com.rostis.lick.config.AppConfig
import com.rostis.lick.db.LickDatabase
import com.rostis.lick.db.Migrations
import com.rostis.lick.protocol.ApiError
import com.rostis.lick.protocol.LickJson
import io.ktor.http.*
import io.ktor.http.ContentType.Application.Json
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.forwardedheaders.*
import io.ktor.server.plugins.ratelimit.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.slf4j.event.Level

fun main(args: Array<String>) = EngineMain.main(args)

fun Application.module() {
    val config = AppConfig.load(environment.config)
    val db = LickDatabase(config.db)
    monitor.subscribe(ApplicationStopped) { db.close() }
    Migrations.run(db.dataSource)   // база недоступна или миграция сломана — сервер не стартует

    // «ручной DI» (раздел 4.2): создаём объекты и передаём зависимости через конструктор
    val tokens = TokenService(config.jwt)
    val auth = AuthService(db, UserRepository(), RefreshTokenRepository(), PasswordHasher(), tokens, config.jwt)

    install(CallLogging) {
        level = Level.INFO
        filter { call -> call.request.path() != "/health" }   // пингер мониторинга не засоряет логи
    }
    // За Caddy: настоящий IP клиента из X-Forwarded-For, иначе лимиты по IP — один на весь мир.
    // Доверять заголовку можно, только пока Ktor наружу не торчит и к нему ходит один Caddy (раздел 14.3).
    install(XForwardedHeaders)
    install(ContentNegotiation) { json(LickJson) }   // общий с клиентом, из :core
    install(Authentication) { jwt("auth") { tokens.configure(this) } }
    install(RateLimit) { RateLimits.configure(this) }
    install(StatusPages) {
        exception<UnauthorizedException> { call, e -> call.respond(HttpStatusCode.Unauthorized, ApiError(e.code)) }
        exception<ConflictException> { call, e -> call.respond(HttpStatusCode.Conflict, ApiError(e.code)) }
        // Битый JSON или не хватает поля в теле — ошибка клиента, а не 500
        exception<BadRequestException> { call, _ -> call.respond(HttpStatusCode.BadRequest, ApiError(ErrorCodes.BAD_REQUEST)) }
        exception<ForbiddenException> { call, e -> call.respond(HttpStatusCode.Forbidden, ApiError(e.code)) }
        exception<NotFoundException> { call, e -> call.respond(HttpStatusCode.NotFound, ApiError(e.code)) }
        exception<ValidationException> { call, e -> call.respond(HttpStatusCode.BadRequest, ApiError(e.code)) }
        exception<Throwable> { call, e ->
            call.application.log.error("Unhandled", e)
            call.respond(HttpStatusCode.InternalServerError, ApiError(ErrorCodes.INTERNAL))
        }
    }

    routing {
        get("/health") { call.respondText("ok") }   // для мониторинга и docker healthcheck
        authRoutes(auth)                            // /api/auth/... — без токена
        authenticate("auth") {
            rateLimit(RateLimits.API) {
                meRoutes(auth)                      // GET /api/me
            }
        }
    }
}
