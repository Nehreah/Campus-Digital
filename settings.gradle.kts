import org.gradle.api.initialization.resolve.RepositoriesMode

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "CampusDigital"

// Las convenciones de build viven en un build incluido.
includeBuild("build-logic")

// Una sola fuente de repositorios para todo el proyecto: evita que un módulo
// declare repositorios propios y garantiza que todos resuelven lo mismo.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Módulos de la fase 0.2 (el resto se añade en fases posteriores).
include(":app")
include(":core:model")
include(":core:common")
include(":core:domain")
include(":core:security")
include(":core:database")
include(":core:network")
include(":core:data")
include(":core:designsystem")
include(":feature:perfil")
include(":feature:feed")
include(":feature:share")
include(":feature:carrera")
include(":feature:importer")
include(":feature:campus")
include(":feature:asuntos")
include(":feature:historia")
include(":feature:horario")
include(":feature:tasks")
include(":platform:pdf")
include(":platform:files")
include(":platform:contacts")
include(":platform:notifications")
include(":platform:share")
include(":platform:bluetooth")
include(":platform:updates-foss")
include(":platform:updates-play")
include(":arquitectura")
include(":tools:schedule-build")
include(":tools:feedctl")
include(":tools:campus-build")
