package com.rostis.lick.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.util.Properties
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual fun databaseDriverModule(): Module = module {
    single<SqlDriver> { JdbcSqliteDriver("jdbc:sqlite:$DATABASE_NAME", Properties(), LickDatabase.Schema) }
}
