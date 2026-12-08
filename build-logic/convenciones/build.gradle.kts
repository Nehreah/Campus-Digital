plugins {
    `kotlin-dsl`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.kotlin.compose.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kotlinJvm") {
            id = "campodigital.kotlin.jvm"
            implementationClass = "campodigital.ConvencionKotlinJvm"
        }
        register("kmpBiblioteca") {
            id = "campodigital.kmp.biblioteca"
            implementationClass = "campodigital.ConvencionKmpBiblioteca"
        }
        register("androidBiblioteca") {
            id = "campodigital.android.biblioteca"
            implementationClass = "campodigital.ConvencionAndroidBiblioteca"
        }
        register("androidAplicacion") {
            id = "campodigital.android.aplicacion"
            implementationClass = "campodigital.ConvencionAndroidAplicacion"
        }
        register("androidCompose") {
            id = "campodigital.android.compose"
            implementationClass = "campodigital.ConvencionAndroidCompose"
        }
    }
}
