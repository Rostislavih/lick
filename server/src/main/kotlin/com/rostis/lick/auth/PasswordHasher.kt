package com.rostis.lick.auth

import at.favre.lib.crypto.bcrypt.BCrypt

/**
 * Хэш пароля через bcrypt (раздел 8.1). В базе лежит только результат hash():
 * в нём уже есть соль и cost, поэтому отдельно их хранить не нужно.
 *
 * bcrypt нарочно медленный (cost 12 ≈ 0,2–0,3 с): перебор украденных хэшей становится дорогим.
 * Поэтому вызывать на Dispatchers.Default и вне транзакции.
 */
class PasswordHasher(private val cost: Int = 12) {
    fun hash(password: String): String =
        BCrypt.withDefaults().hashToString(cost, password.toCharArray())

    fun verify(password: String, hash: String): Boolean =
        BCrypt.verifyer().verify(password.toCharArray(), hash).verified

    /**
     * Для входа с несуществующим username: тратим столько же времени, сколько на настоящую проверку.
     * Иначе по скорости ответа можно перебрать, какие логины зарегистрированы.
     */
    fun verifyAgainstDummy(password: String) {
        verify(password, dummyHash)
    }

    private val dummyHash by lazy { hash("dummy-password-for-timing") }

    companion object {
        /** bcrypt учитывает только первые 72 байта, длиннее — библиотека бросает исключение. */
        const val MAX_PASSWORD_BYTES = 72
    }
}
