package com.rostis.lick.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncStateTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { LickDatabase.Schema.create(it) }
    private val db = LickDatabase(driver)

    @Test
    fun putThenGetReturnsLastValue() {
        assertNull(db.syncStateQueries.get("events").executeAsOneOrNull())
        db.syncStateQueries.put("events", "10")
        db.syncStateQueries.put("events", "42")
        assertEquals("42", db.syncStateQueries.get("events").executeAsOne())
    }
}
