plugins {
    id("campodigital.android.biblioteca")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.campusdigital.platform.pdf"

    defaultConfig {
        // PdfBox-Android ya trae sus reglas de R8 en el AAR; este archivo es
        // el punto para excepciones propias del lector.
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    // `api`: la interfaz expone `Resultado` en su firma pública.
    api(project(":core:common"))
    api(project(":core:domain"))
    implementation(libs.pdfbox.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    // La extracción real de PDF necesita PdfBox sobre Android.
    androidTestImplementation(libs.androidx.test.junit)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
