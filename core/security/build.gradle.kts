plugins {
    id("campodigital.android.biblioteca")
}

android {
    namespace = "com.campusdigital.core.security"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.tink.android)

    // El Keystore solo existe en un dispositivo real: pruebas instrumentadas.
    androidTestImplementation(libs.androidx.test.junit)

    // AEAD y Ed25519 se prueban en JVM; DataStore usa un archivo temporal.
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
