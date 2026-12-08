package campodigital

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Convención para bibliotecas Kotlin Multiplatform con destino Android.
 *
 * El módulo declara su namespace y sus objetivos con el bloque
 * `kotlin { androidLibrary { ... } }`; esta convención solo fija el JDK y
 * aplica los dos plugins que deben ir siempre juntos.
 */
class ConvencionKmpBiblioteca : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")
            extensions.configure<KotlinMultiplatformExtension> {
                jvmToolchain(JdkSoportado.VERSION)
                jvm()
            }
        }
    }
}
