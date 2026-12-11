plugins {
    id("campodigital.android.biblioteca")
    id("campodigital.android.compose")
}

android {
    namespace = "com.campusdigital.platform.contacts"
}

dependencies {
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
