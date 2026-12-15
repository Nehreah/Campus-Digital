import campodigital.TareaGenerarCampus
import campodigital.TareaGenerarHorario
import org.gradle.api.attributes.Usage

plugins {
    id("campodigital.android.aplicacion")
    id("campodigital.android.compose")
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.campusdigital"
    defaultConfig {
        applicationId = "com.campusdigital"
        versionCode = 1
        versionName = "0.1.0"
        // Distribución opcional por arquitectura. Sin propiedad se mantiene el APK universal.
        providers.gradleProperty("campusAbi").orNull?.let { abi ->
            require(abi in setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")) {
                "campusAbi no es una ABI Android admitida: $abi"
            }
            ndk { abiFilters.add(abi) }
        }
    }

    flavorDimensions += "distribucion"
    productFlavors {
        // Sabor para Google Play: única dependencia propietaria (actualizaciones).
        create("play") {
            dimension = "distribucion"
            isDefault = true
        }
        // Sabor libre: GitHub Releases y F-Droid, sin nada propietario.
        create("foss") {
            dimension = "distribucion"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

val generadorHorario by configurations.creating {
    isCanBeConsumed = false
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}

val generarHorario by tasks.registering(TareaGenerarHorario::class) {
    group = "build"
    description = "Valida el JSON del SIRA y genera el paquete de horario del APK."
    jsonSira.set(rootProject.layout.projectDirectory.file("tools/schedule-build/datos/Horarios_SIRA.json"))
    generador.from(generadorHorario)
    assets.set(layout.buildDirectory.dir("generated/assets/horario"))
}

val generadorCampus by configurations.creating {
    isCanBeConsumed = false
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}

val dirFuentesCampus =
    listOf(
        rootProject.layout.projectDirectory.dir("content/campus/fuentes").asFile,
        rootProject.layout.projectDirectory.asFile.parentFile.resolve("Univalle"),
    ).firstOrNull { it.isDirectory }

val generarCampus by tasks.registering(TareaGenerarCampus::class) {
    group = "build"
    description = "Genera edificios.json, informe_campus.md y campus.db (SQLite FTS) en assets."
    if (dirFuentesCampus != null) {
        origenCampus.set(dirFuentesCampus)
    }
    generador.from(generadorCampus)
    assets.set(layout.buildDirectory.dir("generated/assets/campus"))
}

// Recuperación explícita de los assets originales del APK si no existen fuentes editoriales.
if (dirFuentesCampus == null) {
    android {
        sourceSets {
            getByName("main") {
                assets.directories.add(rootProject.file("content/campus/precargado").path)
            }
        }
    }
}

androidComponents {
    onVariants { variante ->
        variante.sources.assets?.addGeneratedSourceDirectory(generarHorario, TareaGenerarHorario::assets)
        if (dirFuentesCampus != null) variante.sources.assets?.addGeneratedSourceDirectory(generarCampus, TareaGenerarCampus::assets)
    }
}

dependencies {
    generadorHorario(project(":tools:schedule-build"))
    generadorCampus(project(":tools:campus-build"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:domain"))
    implementation(project(":core:database"))
    implementation(project(":core:security"))
    implementation(project(":core:network"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:perfil"))
    implementation(project(":feature:feed"))
    implementation(project(":feature:share"))
    implementation(project(":feature:carrera"))
    implementation(project(":feature:tasks"))
    implementation(project(":feature:importer"))
    implementation(project(":feature:campus"))
    implementation(project(":feature:asuntos"))
    implementation(project(":feature:historia"))
    implementation(project(":platform:pdf"))
    implementation(project(":platform:files"))
    implementation(project(":platform:notifications"))
    implementation(project(":platform:bluetooth"))
    implementation(project(":platform:share"))
    "fossImplementation"(project(":platform:updates-foss"))
    "playImplementation"(project(":platform:updates-play"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)


    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    // Inyección de dependencias verificada en compilación (ADR 0001).
    implementation(libs.kotlin.inject.runtime)
    ksp(libs.kotlin.inject.compiler.ksp)
    implementation(libs.sqldelight.runtime)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Pruebas JVM de la regla de visibilidad del botón flotante.
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    // Pruebas de interfaz (requieren dispositivo o emulador).
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

// Presupuesto de tamaño del APK universal libre (fase 0.5 y 16.3).
// Se mide sobre el sabor foss para que el número sea público y comparable.
val limiteApkBytes = 25L * 1024 * 1024
val apkFossRelease =
    layout.buildDirectory
        .file("outputs/apk/foss/release/app-foss-release-unsigned.apk")
        .get()
        .asFile

val verificarPresupuesto by tasks.registering {
    group = "verificación"
    description = "Comprueba que el APK foss no supera el presupuesto de tamaño."
    dependsOn("assembleFossRelease")
    notCompatibleWithConfigurationCache("Lee el APK generado por otra tarea")

    doLast {
        check(apkFossRelease.isFile) { "No se encontró el APK esperado en ${apkFossRelease.path}" }
        val tamano = apkFossRelease.length()
        val megas = tamano / 1024.0 / 1024.0
        val limiteMegas = limiteApkBytes / 1024.0 / 1024.0
        println("APK foss: %.2f MB (límite %.0f MB)".format(megas, limiteMegas))
        check(tamano <= limiteApkBytes) {
            "El APK foss supera el presupuesto: $tamano > $limiteApkBytes bytes"
        }
    }
}
