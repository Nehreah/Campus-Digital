package campodigital

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Habilita Compose en un módulo Android.
 *
 * No añade dependencias: cada módulo declara las suyas con el catálogo
 * (`libs.androidx.compose.*`). Así el catálogo sigue siendo la única fuente de
 * versiones y las convenciones solo fijan comportamiento.
 */
class ConvencionAndroidCompose : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            extensions.configure<CommonExtension> {
                buildFeatures.compose = true
            }
        }
    }
}
