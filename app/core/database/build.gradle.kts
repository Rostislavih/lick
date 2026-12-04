import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.sqldelight)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    // jvm нужен только для быстрых тестов commonTest на Windows; desktop не развиваем
    jvm()

    android {
        namespace = "com.rostis.lick.core.database"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        androidMain.dependencies { implementation(libs.sqldelight.androidDriver) }
        iosMain.dependencies { implementation(libs.sqldelight.nativeDriver) }
        jvmMain.dependencies { implementation(libs.sqldelight.sqliteDriver) }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

sqldelight {
    databases {
        create("LickDatabase") {
            packageName.set("com.rostis.lick.core.database")
        }
    }
    linkSqlite.set(true)   // iOS: слинковать системный sqlite3
}
