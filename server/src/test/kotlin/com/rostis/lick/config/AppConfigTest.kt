package com.rostis.lick.config

import io.ktor.server.config.*
import kotlin.test.*
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class AppConfigTest {
    @Test
    fun readsDefaultsFromApplicationYaml() {
        val config = AppConfig.load(ApplicationConfig("application.yaml"))

        assertEquals(
            DbConfig(url = "jdbc:postgresql://localhost:5433/lick", user = "lick", password = "lick"),
            config.db,
        )
        assertEquals(JwtConfig(JwtConfig.DEV_SECRET, "lick-local", 15.minutes, 30.days), config.jwt)
    }

    @Test
    fun prodRefusesToStartWithDevSecret() {
        val error = assertFailsWith<IllegalArgumentException> {
            JwtConfig(JwtConfig.DEV_SECRET, "lick-prod", 15.minutes, 30.days)
        }
        assertEquals("JWT_SECRET is not set for lick-prod", error.message)
    }

    @Test
    fun shortSecretIsRejected() {
        assertFailsWith<IllegalArgumentException> { JwtConfig("short", "lick-local", 15.minutes, 30.days) }
    }

    @Test
    fun secretIsNotPrinted() {
        assertFalse(JwtConfig.DEV_SECRET in JwtConfig(JwtConfig.DEV_SECRET, "lick-local", 15.minutes, 30.days).toString())
    }
}
