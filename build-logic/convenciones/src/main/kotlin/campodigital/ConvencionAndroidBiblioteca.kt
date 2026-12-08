package campodigital

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * Convención para bibliotecas Android (interfaz, datos y plataforma).
 *
 * AGP 9 incorpora Kotlin: no se aplica `org.jetbrains.kotlin.android`, solo el
 * plugin de Android y el bloque `kotlin` que AGP registra.
 */
class ConvencionAndroidBiblioteca : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                compileSdk = AndroidSoportado.COMPILE_SDK
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_21
                    targetCompatibility = JavaVersion.VERSION_21
                }
                defaultConfig.minSdk = AndroidSoportado.MIN_SDK
            }
            extensions.configure<KotlinAndroidProjectExtension> {
                jvmToolchain(JdkSoportado.VERSION)
            }
        }
    }
}

/** Parámetros de Android compartidos por todas las convenciones. */
internal object AndroidSoportado {
    const val COMPILE_SDK = 37
    const val MIN_SDK = 26
    const val TARGET_SDK = 36
}
