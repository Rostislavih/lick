package com.rostis.lick.auth

import com.rostis.lick.db.RefreshTokens
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.OffsetDateTime

/** Сессии входа (раздел 8.4). Методы — внутри db.dbQuery { }, как в UserRepository. */
class RefreshTokenRepository {

    /** @return id строки — это sid, который попадёт в JWT. */
    fun create(userId: Long, tokenHash: String, deviceName: String?, expiresAt: OffsetDateTime): Long =
        RefreshTokens.insertAndGetId {
            it[RefreshTokens.userId] = userId
            it[RefreshTokens.tokenHash] = tokenHash
            it[RefreshTokens.deviceName] = deviceName
            it[RefreshTokens.expiresAt] = expiresAt
        }.value

    /**
     * Обмен refresh-токена: старый хэш заменяется новым в той же строке, sid не меняется
     * (это всё ещё тот же вход на том же устройстве).
     *
     * FOR UPDATE: два одновременных /refresh с одним токеном не могут оба выиграть —
     * второй дождётся первого, а хэша уже нет. Без этого из одного токена вышло бы две живые пары.
     *
     * @return кому принадлежит сессия, или null: такого токена нет, он отозван или истёк.
     */
    fun rotate(oldHash: String, newHash: String, newExpiresAt: OffsetDateTime, now: OffsetDateTime): UserPrincipal? {
        val row = RefreshTokens.selectAll()
            .where {
                (RefreshTokens.tokenHash eq oldHash) and
                    RefreshTokens.revokedAt.isNull() and
                    (RefreshTokens.expiresAt greater now)
            }
            .forUpdate()
            .singleOrNull()
            ?: return null

        val sid = row[RefreshTokens.id].value
        RefreshTokens.update({ RefreshTokens.id eq sid }) {
            it[tokenHash] = newHash
            it[expiresAt] = newExpiresAt
        }
        return UserPrincipal(row[RefreshTokens.userId], sid)
    }

    /** Сессия не отозвана и не истекла. Понадобится сокету (раздел 8.3) и logout (шаг 7a). */
    fun isActive(sid: Long, now: OffsetDateTime): Boolean =
        RefreshTokens.selectAll()
            .where { (RefreshTokens.id eq sid) and RefreshTokens.revokedAt.isNull() and (RefreshTokens.expiresAt greater now) }
            .empty()
            .not()
}
