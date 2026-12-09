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
            // Esquema de referencia de cada versión; la fase 4.1 lo usará para
            // comprobar la migración 1→2 antes de publicarla.
            schemaOutputDirectory.set(file("src/main/sqldelight/databases"))
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:security"))
    implementation(libs.sqldelight.runtime)
    implementation(libs.sqldelight.android.driver)
    implementation(libs.kotlinx.coroutines.android)

    // Cifrado en reposo de la base (fase 2.3).
    implementation(libs.sqlcipher.android)

    // Pruebas de CRUD en JVM con el driver SQLite de escritorio.
    testImplementation(libs.sqldelight.sqlite.driver)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    // Prueba de cifrado real (SQLCipher) en emulador o dispositivo.
    androidTestImplementation(libs.androidx.test.junit)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
