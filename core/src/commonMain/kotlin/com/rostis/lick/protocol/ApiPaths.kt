package com.rostis.lick.protocol

/** Пути REST API. Сервер регистрирует маршруты по ним, клиент по ним шлёт запросы. */
object ApiPaths {
    /** Всё под этим префиксом работает без access-токена. */
    const val AUTH_PREFIX = "/api/auth/"

    const val REGISTER = AUTH_PREFIX + "register"
    const val LOGIN = AUTH_PREFIX + "login"
    const val REFRESH = AUTH_PREFIX + "refresh"
    const val ME = "/api/me"
}
