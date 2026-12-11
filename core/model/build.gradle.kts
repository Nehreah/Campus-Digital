plugins {
    id("campodigital.kmp.biblioteca")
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
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
