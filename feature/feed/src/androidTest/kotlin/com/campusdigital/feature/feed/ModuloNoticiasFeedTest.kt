package com.campusdigital.feature.feed

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.feed.NivelEntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayOutputStream

class ModuloNoticiasFeedTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun muestraTarjetasConYSinImagenYModoOfflineCuandoEstaDesplegado() {
        val imagenBytes = crearPngPrueba()
        val entradas =
            listOf(
                EntradaFeed(
                    id = "1",
                    tipo = TipoEntradaFeed.NOTICIA,
                    nivel = NivelEntradaFeed.IMPORTANTE,
                    titulo = "Jornada académica",
                    resumen = "Inicio de inscripciones el lunes.",
                    cuerpo = "Detalle completo de horarios y requisitos.",
                    enlace = "https://universidad.edu/noticias/1",
                    publicadoEpochSeg = 1_770_000_000L,
                    imagen =
                        ImagenFeed(
                            archivo = "img/1.webp",
                            sha256 = "abc123",
                            bytes = imagenBytes.size,
                            ancho = 640,
                            alto = 360,
                            alt = "Edificio central del campus",
                            atribucion = "Oficina de Comunicación",
                        ),
                ),
                EntradaFeed(
                    id = "2",
                    tipo = TipoEntradaFeed.ALERTA,
                    nivel = NivelEntradaFeed.CRITICO,
                    titulo = "Corte programado de red",
                    resumen = "Ventana nocturna de mantenimiento.",
                    publicadoEpochSeg = 1_770_000_100L,
                    imagen = null,
                ),
            )

        regla.setContent {
            TemaCampusDigital {
                ModuloNoticiasFeed(
                    estado =
                        EstadoNoticiasFeed(
                            desplegado = true,
                            entradas = entradas,
                            imagenesPorHash = mapOf("abc123" to imagenBytes),
                            desdeCache = true,
                            mensajeAviso = "Sin conexión: mostrando noticias guardadas.",
                        ),
                    alAlternarDesplegado = {},
                    alActualizar = {},
                    alAbrirAjustes = {},
                    alGuardarAjustes = {},
                )
            }
        }

        regla.onNodeWithText("Noticias de la U").assertIsDisplayed()
        regla.onNodeWithText("2 aviso(s) · caché local").assertIsDisplayed()
        regla.onNodeWithText("Sin conexión: mostrando noticias guardadas.").assertIsDisplayed()
        regla.onNodeWithText("Jornada académica").assertIsDisplayed()
        regla.onNodeWithContentDescription("Edificio central del campus").assertIsDisplayed()
        regla.onNodeWithText("Imagen: Oficina de Comunicación").assertIsDisplayed()
        regla.onNodeWithText("Corte programado de red").assertIsDisplayed()
    }

    @Test
    fun alternarDesplegadoYDialogoDeAjustesDisparanAcciones() {
        var alternado = false
        var ajustesAbiertos = false

        regla.setContent {
            TemaCampusDigital {
                ModuloNoticiasFeed(
                    estado = EstadoNoticiasFeed(desplegado = false, mostrandoAjustes = true),
                    alAlternarDesplegado = { alternado = true },
                    alActualizar = {},
                    alAbrirAjustes = { ajustesAbiertos = it },
                    alGuardarAjustes = {},
                )
            }
        }

        regla.onNodeWithText("Ajustes de noticias").assertIsDisplayed()
        regla.onNodeWithText("Descargar imágenes solo con Wi-Fi").assertIsDisplayed()
        regla.onNodeWithText("Cancelar").performClick()
        assertTrue(!ajustesAbiertos)

        regla.onNodeWithText("Noticias de la U").performClick()
        assertTrue(alternado)
    }

    private fun crearPngPrueba(): ByteArray {
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val salida = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, salida)
        bitmap.recycle()
        return salida.toByteArray()
    }
}
