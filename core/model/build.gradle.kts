plugins {
    id("campodigital.kmp.biblioteca")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidLibrary {
        namespace = "com.campusdigital.core.model"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            // `api`: las firmas públicas exponen `StateFlow` y `Resultado`.
            api(libs.kotlinx.coroutines.core)
            api(project(":core:common"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
