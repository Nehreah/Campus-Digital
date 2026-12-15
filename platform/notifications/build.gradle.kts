plugins {
    id("campodigital.android.biblioteca")
}

android {
    namespace = "com.campusdigital.platform.notifications"
}

dependencies {
    api(project(":core:common"))
    api(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
