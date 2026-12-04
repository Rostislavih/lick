package com.rostis.lick.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

// TODO(mac): проверить, что база создаётся и переживает перезапуск
internal actual fun databaseDriverModule(): Module = module {
    single<SqlDriver> { NativeSqliteDriver(LickDatabase.Schema, DATABASE_NAME) }
}
