plugins {
    id("campodigital.android.biblioteca")
    alias(libs.plugins.sqldelight)
}

android {
    namespace = "com.campusdigital.core.database"
}

sqldelight {
    databases {
        create("CampusDigitalBase") {
            packageName = "com.campusdigital.core.database"
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.sqldelight.runtime)
    implementation(libs.sqldelight.android.driver)
    implementation(libs.kotlinx.coroutines.android)

    // Pruebas de CRUD en JVM con el driver SQLite de escritorio.
    testImplementation(libs.sqldelight.sqlite.driver)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
