package com.campusdigital.navegacion

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.campusdigital.core.database.campus.LectorDeCampusSqlite
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.asuntos.PantallaAsuntos
import com.campusdigital.feature.asuntos.SeccionAsuntos
import com.campusdigital.feature.campus.FiltrosCampus
import com.campusdigital.feature.campus.PantallaCampus
import com.campusdigital.notificaciones.recordarAvisosDeModeracion

/** Subgrafo de Campus (mapa y catálogo) y Asuntos estudiantiles. */
internal fun NavGraphBuilder.grafoCampusYAsuntos(
    componente: ComponenteApp,
    clavePerfil: String,
    importacion: ImportacionPendiente,
    edificioSeleccionado: String?,
    codigoDetalleCampus: String?,
    navegarAlAmpliar: Boolean,
    alLimpiarSeleccion: () -> Unit,
    alCambiarDetalleCampus: (String?) -> Unit,
) {
    composable(Destino.CAMPUS.ruta) {
        val contexto = LocalContext.current.applicationContext
        val lector = remember(contexto) { LectorDeCampusSqlite(contexto) }
        val cargar: suspend () -> List<EdificioCampus> = remember(lector) { suspend { lector.buscar() } }
        val cargarFotos: suspend (String) -> List<FotoCampus> = remember(lector) { { codigo -> lector.fotografiasPorCodigo(codigo) } }
        val buscar: suspend (String, FiltrosCampus) -> List<EdificioCampus> =
            remember(lector) {
                { texto, filtros ->
                    lector.buscar(
                        consulta = texto,
                        zona = filtros.zona,
                        categoria = filtros.categoria,
                        estado = if (filtros.soloProyectados) EstadoEdificio.PROYECTADO else null,
                        ocultarProyectados = filtros.ocultarProyectados,
                    )
                }
            }
        BackHandler(enabled = codigoDetalleCampus != null) { alCambiarDetalleCampus(null) }
        val agendaMapa = recordarAgendaMapa(componente, clavePerfil to importacion)
        val banderas = recordarBanderasPilotoTema()
        TemaCampusDigital(temaAlternativo = banderas.campus) {
            PantallaCampus(
                cargarCatalogo = cargar,
                edificioSeleccionado = edificioSeleccionado,
                alLimpiarSeleccion = alLimpiarSeleccion,
                codigoDetalle = codigoDetalleCampus,
                alAbrirDetalle = alCambiarDetalleCampus,
                alCerrarDetalle = { alCambiarDetalleCampus(null) },
                cargarFotos = cargarFotos,
                buscarCatalogo = buscar,
                iniciarEnMapa = true,
                bloques = agendaMapa.bloques,
                clavePerfil = clavePerfil,
                errorAgenda = agendaMapa.errorLectura,
                iniciarNavegacion = navegarAlAmpliar,
            )
        }
    }
    composable(Destino.ASUNTOS.ruta) {
        var idSeccion by rememberSaveable { mutableStateOf(SeccionAsuntos.INICIO.id) }
        val seccion = SeccionAsuntos.desdeId(idSeccion)
        val padre = seccion.padre
        BackHandler(enabled = padre != null) { padre?.let { idSeccion = it.id } }
        PantallaAsuntos(
            seccion = seccion,
            alAbrir = { idSeccion = it.id },
            avisos = recordarAvisosDeModeracion(),
            objetos = componente.accesoObjetos,
        )
    }
}
