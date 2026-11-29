package com.rostis.lick.auth

import com.rostis.lick.db.Users
import com.rostis.lick.protocol.UserDto
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insertIgnoreAndGetId
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll

/**
 * SQL по таблице users. Ничего не знает про HTTP и права (раздел 5).
 * Методы вызываются внутри db.dbQuery { }: транзакцией управляет сервис, а не репозиторий,
 * чтобы несколько запросов к разным таблицам попадали в одну транзакцию.
 */
class UserRepository {
    data class Credentials(val userId: Long, val passwordHash: String)

    /** @return id нового пользователя или null, если username уже занят (ON CONFLICT DO NOTHING). */
    fun create(username: String, displayName: String, passwordHash: String): Long? =
        Users.insertIgnoreAndGetId {
            it[Users.username] = username
            it[Users.displayName] = displayName
            it[Users.passwordHash] = passwordHash
        }?.value

    fun findCredentials(username: String): Credentials? =
        Users.select(Users.id, Users.passwordHash)
            .where { Users.username eq username }
            .singleOrNull()
            ?.let { Credentials(it[Users.id].value, it[Users.passwordHash]) }

    fun findById(userId: Long): UserDto? =
        Users.selectAll()
            .where { Users.id eq userId }
            .singleOrNull()
            ?.toDto()

    private fun ResultRow.toDto() = UserDto(
        id = this[Users.id].value,
        username = this[Users.username],
        displayName = this[Users.displayName],
    )
}
