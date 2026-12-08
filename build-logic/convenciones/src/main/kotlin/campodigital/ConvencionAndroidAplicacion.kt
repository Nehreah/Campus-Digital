package campodigital

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * Convención para el módulo `:app`.
 *
 * Aplica la aplicación Android y el compilador de Compose. El `namespace`, el
 * `applicationId`, la versión y las dependencias concretas viven en el módulo.
 */
class ConvencionAndroidAplicacion : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            extensions.configure<ApplicationExtension> {
                compileSdk = AndroidSoportado.COMPILE_SDK
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_21
                    targetCompatibility = JavaVersion.VERSION_21
                }
                buildFeatures.compose = true
                defaultConfig {
                    minSdk = AndroidSoportado.MIN_SDK
                    targetSdk = AndroidSoportado.TARGET_SDK
                }
            }
            extensions.configure<KotlinAndroidProjectExtension> {
                jvmToolchain(JdkSoportado.VERSION)
            }
        }
    }
}
