package com.campusdigital.feature.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.feed.NivelEntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed
import com.campusdigital.core.model.feed.AjustesDelFeed
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ControladorDeFeedTest {
    @Test
    fun sinConexionMuestraCacheLocalYAviso() =
        runTest {
            val entrada = crearEntrada(id = "n1", conImagen = true)
            val controlador =
                crearControlador(
                    ambito = this,
                    cacheInicial = CargaDeNoticias(listOf(entrada), desdeCache = true),
                    respuestaRed = Resultado.Fallo(ErrorDeOperacion("red_offline", "Sin conexión")),
                    wifiActivo = true,
                )

            controlador.iniciar()
            advanceUntilIdle()

            val estado = controlador.estado.value
            assertTrue(estado.desdeCache)
            assertEquals(1, estado.entradas.size)
            assertEquals("No se pudo actualizar: mostrando noticias guardadas.", estado.mensajeAviso)
            assertTrue(estado.imagenesPorHash.containsKey("hash1"))
        }

    @Test
    fun respetaAjusteSoloWifiAlDescargarImagenes() =
        runTest {
            val entrada = crearEntrada(id = "n2", conImagen = true)
            var descargasPermitidas = 0
            val repo = RepositorioAjustesMemoria(AjustesDelFeed(imagenesSoloWifi = true))
            val controlador =
                ControladorDeFeed(
                    ambito = this,
                    leerCache = { null },
                    sincronizarRed = { Resultado.Exito(CargaDeNoticias(listOf(entrada), desdeCache = false)) },
                    cargarImagen = { _, permitir ->
                        if (permitir) {
                            descargasPermitidas += 1
                            byteArrayOf(1, 2, 3)
                        } else {
                            null
                        }
                    },
                    esWifiActivo = { false },
                    ajustesRepo = repo,
                )

            controlador.iniciar()
            advanceUntilIdle()
            val inicial = controlador.estado.value
            assertEquals(0, descargasPermitidas)
            assertTrue(inicial.imagenesPorHash.isEmpty())

            controlador.guardarAjustes(AjustesDelFeed(imagenesSoloWifi = false))
            advanceUntilIdle()
            val actualizado = controlador.estado.value
            assertEquals(1, descargasPermitidas)
            assertFalse(actualizado.ajustes.imagenesSoloWifi)
            assertFalse(actualizado.mostrandoAjustes)
        }

    @Test
    fun falloAlCargarImagenesConservaAjustesYAvisa() =
        runTest {
            val entrada = crearEntrada(id = "n3", conImagen = true)
            val repo = RepositorioAjustesMemoria(AjustesDelFeed(imagenesSoloWifi = true))
            var fallarImagen = false
            val controlador =
                ControladorDeFeed(
                    ambito = this,
                    leerCache = { CargaDeNoticias(listOf(entrada), desdeCache = true) },
                    sincronizarRed = { Resultado.Exito(CargaDeNoticias(listOf(entrada), desdeCache = false)) },
                    cargarImagen = { _, _ ->
                        if (fallarImagen) error("fallo de imagen")
                        null
                    },
                    esWifiActivo = { true },
                    ajustesRepo = repo,
                )

            controlador.iniciar()
            advanceUntilIdle()
            fallarImagen = true
            controlador.guardarAjustes(AjustesDelFeed(imagenesSoloWifi = false))
            advanceUntilIdle()

            assertFalse(repo.obtener().imagenesSoloWifi)
            assertFalse(controlador.estado.value.ajustes.imagenesSoloWifi)
            assertFalse(controlador.estado.value.mostrandoAjustes)
            assertEquals(
                "Ajustes guardados, pero no se pudieron cargar las imágenes.",
                controlador.estado.value.mensajeAviso,
            )
        }

    @Test
    fun actualizacionExitosaLimpiaAvisoYRefrescaEntradas() =
        runTest {
            val vieja = crearEntrada(id = "v1", conImagen = false)
            val nueva = crearEntrada(id = "n2", conImagen = false)
            var llamada = 0
            val controlador =
                ControladorDeFeed(
                    ambito = this,
                    leerCache = { CargaDeNoticias(listOf(vieja), desdeCache = true) },
                    sincronizarRed = {
                        llamada += 1
                        if (llamada == 1) {
                            Resultado.Fallo(ErrorDeOperacion("timeout", "Tiempo agotado"))
                        } else {
                            Resultado.Exito(CargaDeNoticias(listOf(nueva), desdeCache = false))
                        }
                    },
                    cargarImagen = { _, _ -> null },
                    esWifiActivo = { true },
                    ajustesRepo = RepositorioAjustesMemoria(),
                )

            controlador.iniciar()
            advanceUntilIdle()
            assertTrue(controlador.estado.value.desdeCache)

            controlador.actualizar()
            advanceUntilIdle()
            val actual = controlador.estado.value
            assertFalse(actual.desdeCache)
            assertNull(actual.mensajeAviso)
            assertEquals(listOf("n2"), actual.entradas.map { it.id })
        }

    @Test
    fun archivoOfflineDesactivadoConservaEntradasSinConsultarRed() = runTest {
        var ahora = 10L
        val entrada = crearEntrada("n",false).copy(venceEpochSeg = 20L)
        val controlador = ControladorDeFeed(this,{ CargaDeNoticias(listOf(entrada),true,expiraEpochSeg=30L) },
            { error("No debe consultar la red") }, { _, _ -> null }, { false }, RepositorioAjustesMemoria(),
            actualizacionDisponible = false, ahoraEpochSeg = { ahora })
        controlador.iniciar()
        advanceUntilIdle()
        assertEquals(listOf(entrada),controlador.estado.value.entradas)
        ahora = 21L
        controlador.refrescarVigenciaLocal()
        assertTrue(controlador.estado.value.entradas.isEmpty())
        assertEquals(listOf(entrada),controlador.estado.value.archivadas)
        controlador.actualizar()
        advanceUntilIdle()
        assertEquals(listOf(entrada),controlador.estado.value.archivadas)
    }

    private fun crearControlador(
        ambito: TestScope,
        cacheInicial: CargaDeNoticias?,
        respuestaRed: Resultado<CargaDeNoticias>,
        wifiActivo: Boolean,
    ): ControladorDeFeed =
        ControladorDeFeed(
            ambito = ambito,
            leerCache = { cacheInicial },
            sincronizarRed = { respuestaRed },
            cargarImagen = { _, _ -> byteArrayOf(7, 8) }, // Imagen previamente guardada.
            esWifiActivo = { wifiActivo },
            ajustesRepo = RepositorioAjustesMemoria(),
        )

    private fun crearEntrada(
        id: String,
        conImagen: Boolean,
    ): EntradaFeed =
        EntradaFeed(
            id = id,
            tipo = TipoEntradaFeed.NOTICIA,
            nivel = NivelEntradaFeed.INFORMATIVO,
            titulo = "Título $id",
            resumen = "Resumen $id",
            cuerpo = null,
            enlace = null,
            publicadoEpochSeg = 1_770_000_000L,
            venceEpochSeg = null,
            imagen =
                if (conImagen) {
                    ImagenFeed(
                        archivo = "img/a.webp",
                        sha256 = "hash1",
                        bytes = 128,
                        ancho = 400,
                        alto = 200,
                        alt = "Alt",
                        atribucion = "Prensa Universitaria",
                    )
                } else {
                    null
                },
        )
}

private class RepositorioAjustesMemoria(
    inicial: AjustesDelFeed = AjustesDelFeed(),
) : RepositorioAjustesFeed {
    private val flujo = MutableStateFlow(inicial)
    private val notificados = linkedSetOf<String>()

    override fun observar(): Flow<AjustesDelFeed> = flujo

    override suspend fun obtener(): AjustesDelFeed = flujo.value

    override suspend fun guardar(ajustes: AjustesDelFeed) {
        flujo.value = ajustes
    }

    override suspend fun idsYaNotificados(): Set<String> = notificados.toSet()

    override suspend fun marcarNotificados(ids: Collection<String>) {
        notificados.addAll(ids)
    }
}
