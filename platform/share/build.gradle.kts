plugins {
    id("campodigital.android.biblioteca")
}

android {
    namespace = "com.campusdigital.platform.share"
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}

dependencies {
    api(project(":core:common"))
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.zxing.core)
    // Fija la versión transitiva de Lifecycle en la misma del catálogo: core
    // 1.19.1 pide 2.10.0 y la caché offline solo tiene la 2.11.0 verificada.
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    androidTestImplementation(libs.androidx.test.junit)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
