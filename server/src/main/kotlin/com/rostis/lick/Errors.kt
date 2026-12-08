package com.rostis.lick

import com.rostis.lick.protocol.ErrorCodes

/**
 * Ошибка с кодом для клиента. Один и тот же код уходит и в REST (через StatusPages),
 * и в сокет (ServerEvent.Error) — раздел 9.3 гайда.
 * Тело REST-ответа — com.rostis.lick.protocol.ApiError, коды — ErrorCodes (общие с клиентом).
 */
open class ApiException(val code: String) : RuntimeException(code)

class UnauthorizedException(code: String = ErrorCodes.UNAUTHORIZED) : ApiException(code)   // 401: не знаем, кто ты
class ForbiddenException(code: String = ErrorCodes.FORBIDDEN) : ApiException(code)
class NotFoundException(code: String = ErrorCodes.NOT_FOUND) : ApiException(code)
class ValidationException(code: String = ErrorCodes.INVALID) : ApiException(code)
class ConflictException(code: String = ErrorCodes.CONFLICT) : ApiException(code)            // 409: например, username занят
