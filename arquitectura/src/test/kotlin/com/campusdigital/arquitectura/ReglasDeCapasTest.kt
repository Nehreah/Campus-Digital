package com.campusdigital.arquitectura

import com.lemonappdev.konsist.api.Konsist
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Reglas de arquitectura ejecutables (fase 0.3, ampliada en la 2.1).
 *
 * Si alguien importa Android desde un módulo puro, esta prueba falla y la
 * integración continua se detiene. Se ampliará con cada capa nueva.
 */
class ReglasDeCapasTest {
    /** Módulos que deben permanecer sin dependencias de Android. */
    private val modulosPuros =
        mapOf(
            "core/model/src" to "com.campusdigital.core.model",
            "core/common/src" to "com.campusdigital.core.common",
            "core/domain/src" to "com.campusdigital.core.domain",
        )

    @Test
    fun `los modulos puros no dependen de Android`() {
        modulosPuros.keys.forEach { directorio ->
            val infractores =
                Konsist
                    .scopeFromDirectory(directorio)
                    .files
                    .filter { archivo ->
                        archivo.imports.any { importacion ->
                            importacion.name.startsWith("android.") ||
                                importacion.name.startsWith("androidx.")
                        }
                    }

            assertTrue(
                infractores.isEmpty(),
                "$directorio debe ser Kotlin puro. Archivos con imports de Android: " +
                    infractores.joinToString { it.path },
            )
        }
    }

    @Test
    fun `los modulos puros declaran su paquete esperado`() {
        modulosPuros.forEach { (directorio, paquete) ->
            val infractores =
                Konsist
                    .scopeFromDirectory(directorio)
                    .files
                    .filter { archivo ->
                        archivo.packagee?.name?.startsWith(paquete) == false
                    }

            assertTrue(
                infractores.isEmpty(),
                "Paquete inesperado en $directorio (esperado $paquete): " +
                    infractores.joinToString { it.path },
            )
        }
    }

    @Test
    fun `las pantallas no acceden directamente a la base de datos`() {
        val infractores =
            Konsist
                .scopeFromDirectory("feature")
                .files
                .filter { archivo ->
                    archivo.imports.any { importacion ->
                        importacion.name.startsWith("app.cash.sqldelight") ||
                            importacion.name.startsWith("net.sqlcipher")
                    }
                }

        assertTrue(
            infractores.isEmpty(),
            "Las pantallas deben hablar con repositorios, no con SQL: " +
                infractores.joinToString { it.path },
        )
    }
}
