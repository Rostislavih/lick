package com.rostis.lick.protocol

import kotlinx.serialization.Serializable

/**
 * Тело REST-ответа с ошибкой: {"code":"invalid_credentials"}. Подробностей наружу не отдаём.
 * Коды: invalid_credentials, username_taken, invalid_username, unauthorized, ... (раздел 9.3 гайда).
 */
@Serializable
data class ApiError(val code: String)
