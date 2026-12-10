plugins {
    id("campodigital.kmp.biblioteca")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidLibrary {
        namespace = "com.campusdigital.core.domain"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            // Las firmas públicas exponen `Perfil`, `Resultado` y sus errores.
            api(project(":core:model"))
            api(project(":core:common"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotest.property)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
