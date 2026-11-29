package com.rostis.lick.db

import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

// Описание таблиц для Exposed. Сама схема создаётся миграциями (V1__init.sql), не отсюда:
// эти объекты только говорят Kotlin-коду, какие колонки есть.

object Users : LongIdTable("users") {
    val username = text("username")
    val displayName = text("display_name")
    val passwordHash = text("password_hash")
    val createdAt = timestampWithTimeZone("created_at")
}

/** Строка = вход на конкретном устройстве. Её id — это sid в JWT (раздел 8.4). */
object RefreshTokens : LongIdTable("refresh_tokens") {
    val userId = long("user_id")
    val tokenHash = text("token_hash")
    val deviceName = text("device_name").nullable()
    val createdAt = timestampWithTimeZone("created_at")
    val expiresAt = timestampWithTimeZone("expires_at")
    val revokedAt = timestampWithTimeZone("revoked_at").nullable()
}
