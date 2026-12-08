package com.rostis.lick.protocol

/** Пути REST API. Сервер регистрирует маршруты по ним, клиент по ним шлёт запросы. */
object ApiPaths {
    const val REGISTER = "/api/auth/register"
    const val LOGIN = "/api/auth/login"
    const val REFRESH = "/api/auth/refresh"
    const val ME = "/api/me"
}
