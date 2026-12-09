import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension

// Build raíz. Las versiones y los plugins se resuelven con el catálogo
// (gradle/libs.versions.toml) y con las convenciones de build-logic.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

// Bloqueo de dependencias: cada resolución queda fijada en gradle.lockfile.
// Se regenera solo con `--write-locks` (ver tools/reproducibilidad).
allprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}

// Calidad homogénea en todos los módulos del build principal.
subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        parallel = true
    }

    tasks.withType<Detekt>().configureEach {
        jvmTarget = "17"
        // El task `detekt` solo mira src/main por defecto; en los módulos KMP
        // el código vive en src/commonMain y se quedaría sin analizar.
        if (name == "detekt") {
            setSource(fileTree("src") { include("**/*.kt") })
        }
        reports {
            html.required.set(true)
            xml.required.set(true)
            txt.required.set(false)
            sarif.required.set(false)
        }
    }
}
