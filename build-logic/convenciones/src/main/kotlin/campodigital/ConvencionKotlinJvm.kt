package campodigital

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * Convención para módulos Kotlin/JVM puros (dominio, modelo, herramientas).
 *
 * No aplica Android: estos módulos deben poder probarse en la JVM sin emulador
 * y, más adelante, reutilizarse en iOS sin cambios.
 */
class ConvencionKotlinJvm : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(JdkSoportado.VERSION)
                compilerOptions {
                    jvmTarget.set(JdkSoportado.OBJETIVO)
                    freeCompilerArgs.add("-Xjdk-release=${JdkSoportado.VERSION}")
                }
            }
            extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
        }
    }
}

/** Valores de JDK compartidos por todas las convenciones. */
internal object JdkSoportado {
    const val VERSION = 21
    val OBJETIVO = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21
}
