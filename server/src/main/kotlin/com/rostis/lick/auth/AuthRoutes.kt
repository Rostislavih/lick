package com.rostis.lick.auth

import com.rostis.lick.protocol.ApiPaths
import com.rostis.lick.RateLimits
import com.rostis.lick.UnauthorizedException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.plugins.ratelimit.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/** /api/auth/... — без токена, но каждый со своим жёстким лимитом по IP (раздел 9.4). */
fun Route.authRoutes(auth: AuthService) {
    rateLimit(RateLimits.REGISTER) {
        post(ApiPaths.REGISTER) { call.respond(HttpStatusCode.Created, auth.register(call.receive())) }
    }
    rateLimit(RateLimits.LOGIN) {
        post(ApiPaths.LOGIN) { call.respond(auth.login(call.receive())) }
    }
    rateLimit(RateLimits.REFRESH) {
        post(ApiPaths.REFRESH) { call.respond(auth.refresh(call.receive())) }
    }
}

/** Только внутри authenticate("auth") { }. */
fun Route.meRoutes(auth: AuthService) {
    get(ApiPaths.ME) { call.respond(auth.me(call.user().userId)) }
}

/** Кто спрашивает — всегда из токена, никогда из тела запроса (раздел 4.3). */
fun ApplicationCall.user(): UserPrincipal = principal<UserPrincipal>() ?: throw UnauthorizedException()
