package com.rostis.lick.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

// Context регистрирует androidContext(...) при старте Koin в LickApplication
internal actual fun databaseDriverModule(): Module = module {
    single<SqlDriver> { AndroidSqliteDriver(LickDatabase.Schema, get<Context>(), DATABASE_NAME) }
}
