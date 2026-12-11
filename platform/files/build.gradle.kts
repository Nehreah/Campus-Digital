plugins {
    id("campodigital.android.biblioteca")
}

android {
    namespace = "com.campusdigital.platform.files"
}

dependencies {
    api(project(":core:common"))
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
