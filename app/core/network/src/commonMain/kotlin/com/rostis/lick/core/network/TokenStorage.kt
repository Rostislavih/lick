package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens

/**
 * Где лежат токены между запусками.
 * Реальные реализации (DataStore + Keystore, Keychain) — задача волны 1D.
 */
interface TokenStorage {
    suspend fun read(): AuthTokens?
    suspend fun save(tokens: AuthTokens)
    suspend fun clear()
}

/** Хранит токены только в памяти: после перезапуска пользователь снова логинится. */
class InMemoryTokenStorage : TokenStorage {
    private var tokens: AuthTokens? = null
    override suspend fun read(): AuthTokens? = tokens
    override suspend fun save(tokens: AuthTokens) { this.tokens = tokens }
    override suspend fun clear() { tokens = null }
}
