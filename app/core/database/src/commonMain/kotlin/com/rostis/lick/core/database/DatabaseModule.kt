package com.rostis.lick.core.database

import org.koin.core.module.Module
import org.koin.dsl.module

internal const val DATABASE_NAME = "lick.db"

/** Даёт SqlDriver своей платформы. */
internal expect fun databaseDriverModule(): Module

val databaseModule = module {
    includes(databaseDriverModule())
    single { LickDatabase(get()) }
}
