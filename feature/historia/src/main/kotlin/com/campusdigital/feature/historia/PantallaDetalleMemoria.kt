package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PantallaDetalleMemoria(
    id: IdMemoria?,
    progresoLocal: RepositorioProgresoMemoria,
    alVolver: () -> Unit,
    alAbrirRelacionado: (IdMemoria) -> Unit,
    alAbrirFuente: (IdMemoria) -> Unit = {},
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    val scope = rememberCoroutineScope()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var errorProgreso by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    var recarga by remember { mutableIntStateOf(0) }

    fun actualizar(accion: suspend () -> Unit = {}) {
        if (ocupado) return
        ocupado = true
        scope.launch {
            try {
                accion()
                progreso = progresoLocal.obtener()
                errorProgreso = false
            } catch (
                e: CancellationException,
            ) {
                throw e
            } catch (_: Exception) {
                errorProgreso = true
            } finally {
                ocupado = false
            }
        }
    }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    LaunchedEffect(progresoLocal) { actualizar() }
    TemaMemoria {
        val actual = estado
        val detalle =
            remember(actual, id) {
                (actual as? EstadoCatalogoMemoria.Disponible)?.catalogo?.let { c ->
                    id?.let(c::detalle)
                }
            }
        if (detalle == null) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VolverMemoria(alVolver, "Volver")
                EncabezadoMemoria("Detalle histórico", "Consulta local")
                when (actual) {
                    EstadoCatalogoMemoria.Cargando ->
                        AvisoMemoria(
                            EstadoVisualMemoria.CARGANDO,
                            "Consultando el catálogo local.",
                        )
                    is EstadoCatalogoMemoria.Error ->
                        AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = {
                            recarga++
                        })
                    is EstadoCatalogoMemoria.Disponible ->
                        AvisoMemoria(
                            EstadoVisualMemoria.NO_DISPONIBLE,
                            "Este acontecimiento no tiene contenido público respaldado en la versión local.",
                        )
                }
            }
        } else {
            val clave = ClaveContenidoMemoria(detalle.evento.id, TipoContenidoMemoria.ACONTECIMIENTO)
            val marcado = progreso?.marcadores?.any { it.contenido == clave } == true
            val explorado = progreso?.exploraciones?.any { it.contenido == clave } == true
            ContenidoDetalleMemoria(
                detalle,
                alVolver,
                alAbrirRelacionado,
                marcado,
                explorado,
                progreso != null && !ocupado && !errorProgreso,
                {
                    actualizar { progresoLocal.marcar(clave, !marcado, System.currentTimeMillis()) }
                },
                { actualizar { progresoLocal.explorar(clave, System.currentTimeMillis()) } },
                errorProgreso,
                { actualizar() },
                (actual as? EstadoCatalogoMemoria.Disponible)?.aviso,
                alAbrirFuente,
            )
        }
    }
}

@Composable
fun ContenidoDetalleMemoria(
    detalle: DetalleMemoria,
    alVolver: () -> Unit,
    alAbrirRelacionado: (IdMemoria) -> Unit,
    marcado: Boolean = false,
    explorado: Boolean = false,
    habilitado: Boolean = false,
    alMarcar: () -> Unit = {},
    alExplorar: () -> Unit = {},
    errorProgreso: Boolean = false,
    reintentarProgreso: () -> Unit = {},
    aviso: String? = null,
    alAbrirFuente: (IdMemoria) -> Unit = {},
) {
    val evento = detalle.evento
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize().testTag("memoria_detalle_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "encabezado") {
            VolverMemoria(alVolver, "Volver")
            EncabezadoMemoria(evento.titulo, evento.fecha.etiqueta)
            Text(descripcionPrecisionCronologia(evento.fecha), style = MaterialTheme.typography.labelMedium)
            EtiquetaMemoria(nombreTerritorioMemoria(evento.territorio), TipoEtiquetaMemoria.TERRITORIO)
            aviso?.let { Text(it) }
        }
        item(key = "progreso") {
            TarjetaMemoria {
                TituloDetalle("Tu recorrido")
                AccionMemoria(
                    if (marcado) "Quitar de favoritos" else "Guardar en favoritos",
                    alMarcar,
                    Modifier.fillMaxWidth().testTag("memoria_detalle_marcar"),
                    habilitado,
                )
                AccionMemoria(
                    if (explorado) "Explorado" else "Marcar como explorado",
                    alExplorar,
                    Modifier.fillMaxWidth(),
                    habilitado && !explorado,
                )
                if (errorProgreso) {
                    Text("El progreso local no está disponible.")
                    BotonCampus(
                        texto = "Reintentar progreso",
                        onClick = reintentarProgreso,
                        tipo = TipoBoton.TEXTO,
                    )
                }
            }
        }
        item(key = "contexto") {
            TarjetaMemoria {
                TituloDetalle("Contexto y relevancia")
                Text("Territorio: ${nombreTerritorioMemoria(evento.territorio)}")
                evento.pais?.let { Text("País: $it") }
                Text("Fecha registrada: ${evento.fecha.etiqueta}")
                Text(
                    "El contexto documental se identifica en las evidencias contextualizadoras. El catálogo no separa una valoración de relevancia; no se deduce de la fecha ni del territorio.",
                )
            }
        }
        for (tipo in TipoAfirmacion.entries) {
            val grupo = detalle.afirmaciones.filter { it.afirmacion.tipo == tipo }
            if (grupo.isNotEmpty() || tipo == TipoAfirmacion.INTERPRETACION) {
                item(key = "tipo_${tipo.name}") { TituloDetalle(etiquetaAfirmacion(tipo)) }
                if (grupo.isEmpty()) {
                    item(key = "sin_${tipo.name}") {
                        Text("No hay interpretaciones autorizadas para este acontecimiento.")
                    }
                }
                items(grupo, key = { "afirmacion_${it.afirmacion.id.valor}" }) { dato ->
                    TarjetaMemoria {
                        Text(dato.afirmacion.texto)
                        Text("Evidencias asociadas", style = MaterialTheme.typography.titleSmall)
                        dato.evidencias.forEach { respaldo ->
                            Text(
                                "${etiquetaEvidencia(respaldo.evidencia.papel)} · ${respaldo.evidencia.localizador}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(respaldo.fuente.referenciaApa, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item(key = "medios") {
            TituloDetalle("Archivo visual")
            if (detalle.medios.isEmpty()) Text("No hay medios históricos autorizados en esta versión.")
        }
        items(detalle.medios, key = { "medio_${it.medio.id.valor}" }) { dato ->
            TarjetaMemoria {
                Text(dato.medio.pie)
                Text(dato.medio.alt)
                Text("${dato.medio.autor} · ${dato.medio.fechaEtiqueta} · ${dato.medio.licencia}")
                Text(dato.fuente.referenciaApa, style = MaterialTheme.typography.bodySmall)
                Text("Visualización del archivo pendiente de habilitación del paquete multimedia.")
            }
        }
        item(key = "relaciones") {
            TituloDetalle("Acontecimientos relacionados")
            if (detalle.relaciones.isEmpty()) Text("No hay relaciones autorizadas en esta versión.")
        }
        items(
            detalle.relaciones,
            key = { "rel_${it.relacion.desdeId}_${it.relacion.haciaId}_${it.relacion.tipo}" },
        ) { dato ->
            TarjetaMemoria {
                Text(etiquetaRelacion(dato.relacion.tipo), style = MaterialTheme.typography.labelMedium)
                if (dato.relacion.tipo ==
                    TipoRelacion.ANTECEDENTE_DOCUMENTADO
                ) {
                    Text(
                        if (dato.relacion.desdeId ==
                            evento.id
                        ) {
                            "Este acontecimiento es antecedente del relacionado."
                        } else {
                            "El relacionado es antecedente de este acontecimiento."
                        },
                    )
                }
                Text(dato.otro.titulo)
                Text(dato.relacion.fundamento)
                dato.fuentes.forEach { Text(it.referenciaApa, style = MaterialTheme.typography.bodySmall) }
                AccionMemoria("Abrir acontecimiento", { alAbrirRelacionado(dato.otro.id) }, Modifier.fillMaxWidth())
            }
        }
        item(key = "fuentes") { TituloDetalle("Referencias bibliográficas") }
        items(detalle.fuentes, key = { "fuente_${it.id.valor}" }) { fuente ->
            TarjetaMemoria {
                Text(fuente.referenciaApa)
                fuente.doi?.let { Text("DOI: $it", style = MaterialTheme.typography.bodySmall) }
                if (fuente.notaAcceso.isNotBlank()) Text(fuente.notaAcceso, style = MaterialTheme.typography.bodySmall)
                AccionMemoria("Consultar en biblioteca", {
                    alAbrirFuente(fuente.id)
                }, Modifier.fillMaxWidth().testTag("memoria_detalle_fuente_${fuente.id.valor}"))
            }
        }
    }
}

@Composable
private fun TituloDetalle(titulo: String) {
    Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}
