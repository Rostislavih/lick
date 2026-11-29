package com.rostis.lick

import com.rostis.lick.config.DbConfig
import com.rostis.lick.db.TestPostgres
import com.rostis.lick.protocol.LickJson
import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.config.*
import io.ktor.server.testing.*

/** Тот же application.yaml, что и при настоящем запуске, но база — тестовая и у каждого теста своя. */
fun lickTestApplication(
    db: DbConfig = TestPostgres.freshDatabase(),
    block: suspend ApplicationTestBuilder.() -> Unit,
) = testApplication {
    environment {
        config = ApplicationConfig("application.yaml").mergeWith(
            MapApplicationConfig(
                "db.url" to db.url,
                "db.user" to db.user,
                "db.password" to db.password,
            ),
        )
    }
    block()
}

/** Клиент, который сам превращает DTO из :core в JSON и обратно — как будет на настоящем клиенте. */
fun ApplicationTestBuilder.jsonClient(): HttpClient = createClient {
    install(ContentNegotiation) { json(LickJson) }
}
