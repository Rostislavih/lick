package com.rostis.lick

import com.rostis.lick.auth.UserPrincipal
import io.ktor.server.auth.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.ratelimit.*
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Лимиты на REST (раздел 9.4). Превысил — Ktor сам отвечает 429 Too Many Requests.
 * Ключ по IP работает правильно только с XForwardedHeaders: за Caddy иначе у всех один IP.
 */
object RateLimits {
    val REGISTER = RateLimitName("register")
    val LOGIN = RateLimitName("login")
    val REFRESH = RateLimitName("refresh")
    val API = RateLimitName("api")

    fun configure(config: RateLimitConfig) = with(config) {
        register(REGISTER) {                   // массовая регистрация ботов: 10 аккаунтов в час с одного IP
            rateLimiter(limit = 10, refillPeriod = 1.hours)
            requestKey { call -> call.request.origin.remoteAddress }
        }
        register(LOGIN) {                      // перебор паролей: 5 попыток в минуту с одного IP
            rateLimiter(limit = 5, refillPeriod = 1.minutes)
            requestKey { call -> call.request.origin.remoteAddress }
        }
        register(REFRESH) {                    // нормальный клиент обновляет токен раз в 15 минут;
            rateLimiter(limit = 30, refillPeriod = 1.minutes)   // запас — на много устройств за одним NAT
            requestKey { call -> call.request.origin.remoteAddress }
        }
        register(API) {                        // остальное: 100 запросов за 10 секунд на пользователя
            rateLimiter(limit = 100, refillPeriod = 10.seconds)
            requestKey { call -> call.principal<UserPrincipal>()?.userId ?: call.request.origin.remoteAddress }
        }
    }
}
