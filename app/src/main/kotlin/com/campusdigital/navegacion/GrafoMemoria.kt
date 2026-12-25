package com.campusdigital.navegacion

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.campusdigital.core.data.memoria.RepositorioMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.feature.historia.InicioMemoria
import com.campusdigital.feature.historia.PantallaCronologiaMemoria
import com.campusdigital.feature.historia.PantallaArchivoVisual
import com.campusdigital.feature.historia.PantallaPasaporteMemoria
import com.campusdigital.feature.historia.PantallaHistoria
import com.campusdigital.feature.historia.PantallaDetalleMemoria
import com.campusdigital.feature.historia.PantallaBibliotecaMemoria
import com.campusdigital.feature.historia.PantallaRetosMemoria
import com.campusdigital.feature.historia.PantallaRutasMemoria
import com.campusdigital.feature.historia.PantallaLecturasMemoria
import com.campusdigital.feature.historia.SeccionMemoria
import com.campusdigital.feature.historia.SeleccionAtlas
import com.campusdigital.core.model.memoria.TerritorioMemoria
import com.campusdigital.core.model.memoria.IdMemoria
import com.campusdigital.feature.historia.SeccionMemoriaPendiente

private const val RUTA_DETALLE_MEMORIA = "historia/detalle/{id}"

/** Un único NavHost global; 'historia' conserva el contrato de la pestaña antigua. */
internal fun NavGraphBuilder.grafoMemoria(
    controlador: NavHostController,
    progreso: RepositorioProgresoMemoria,
    repositorio: RepositorioMemoria? = null,
) {
    navigation(startDestination = SeccionMemoria.INICIO.ruta, route = Destino.HISTORIA.ruta) {
        composable(SeccionMemoria.INICIO.ruta) { entrada ->
            InicioMemoria(progresoLocal = progreso, repositorioCompartido = repositorio, alAbrir = { seccion, seleccion ->
                // Solo el índice abre rutas fijas; descarta pulsaciones repetidas durante la transición.
                if (seccion in SeccionMemoria.accesos && controlador.currentDestination?.route == SeccionMemoria.INICIO.ruta) {
                    // Guardar únicamente parámetros internos simples, antes de navegar.
                    entrada.savedStateHandle["memoria_consulta"] = seleccion.consulta
                    entrada.savedStateHandle["memoria_territorio"] = seleccion.territorio?.name.orEmpty()
                    entrada.savedStateHandle["memoria_acontecimiento"] = seleccion.acontecimiento?.valor.orEmpty()
                    controlador.navigate(seccion.ruta) { launchSingleTop = true }
                }
            })
        }
        composable(RUTA_DETALLE_MEMORIA, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entrada ->
            val id = entrada.arguments?.getString("id")?.let { runCatching { IdMemoria(it) }.getOrNull() }
            PantallaDetalleMemoria(id, progreso, alVolver = {
                if (controlador.currentBackStackEntry == entrada) controlador.popBackStack()
            }, alAbrirRelacionado = { otro ->
                if (controlador.currentBackStackEntry == entrada && otro != id) controlador.navigate("historia/detalle/${otro.valor}")
            }, alAbrirFuente = { fuente ->
                if (controlador.currentBackStackEntry == entrada) {
                    entrada.savedStateHandle["memoria_fuente"] = fuente.valor
                    controlador.navigate(SeccionMemoria.BIBLIOTECA.ruta) { launchSingleTop = true }
                }
            }, repositorioCompartido = repositorio)
        }
        SeccionMemoria.accesos.forEach { seccion ->
            composable(seccion.ruta) { entrada ->
                val volver: () -> Unit = {
                    if (controlador.currentDestination?.route == seccion.ruta) {
                        if ((seccion == SeccionMemoria.ATLAS && controlador.previousBackStackEntry?.destination?.route == SeccionMemoria.CRONOLOGIAS.ruta) ||
                            (seccion == SeccionMemoria.BIBLIOTECA && controlador.previousBackStackEntry?.destination?.route == RUTA_DETALLE_MEMORIA) ||
                            (seccion == SeccionMemoria.LECTURAS && controlador.previousBackStackEntry?.destination?.route == SeccionMemoria.PASAPORTE.ruta)) {
                            controlador.popBackStack()
                        } else if (!controlador.popBackStack(SeccionMemoria.INICIO.ruta, inclusive = false)) {
                            // Respaldo para una entrada interna sin índice en la pila.
                            controlador.navigate(SeccionMemoria.INICIO.ruta) {
                                popUpTo(Destino.HISTORIA.ruta) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                }
                when (seccion) {
                    SeccionMemoria.ATLAS -> {
                        val origen = controlador.previousBackStackEntry?.savedStateHandle
                        val seleccion = SeleccionAtlas(
                            consulta = origen?.get<String>("memoria_consulta").orEmpty().take(256),
                            territorio = TerritorioMemoria.entries.firstOrNull { it.name == origen?.get<String>("memoria_territorio") },
                            acontecimiento = origen?.get<String>("memoria_acontecimiento")?.takeIf { it.isNotEmpty() }
                                ?.let { runCatching { IdMemoria(it) }.getOrNull() },
                        )
                        val abrirDetalle: (IdMemoria) -> Unit = { id ->
                            if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                        }
                        if (controlador.previousBackStackEntry?.destination?.route == SeccionMemoria.CRONOLOGIAS.ruta) {
                            PantallaHistoria(progresoLocal = progreso, alVolver = volver, seleccionInicial = seleccion, desdeCronologia = true, alAbrirDetalle = abrirDetalle, repositorioCompartido = repositorio)
                        } else PantallaHistoria(progresoLocal = progreso, alVolver = volver, seleccionInicial = seleccion, alAbrirDetalle = abrirDetalle, repositorioCompartido = repositorio)
                    }
                    SeccionMemoria.CRONOLOGIAS -> PantallaCronologiaMemoria(alVolver = volver, alAbrirAtlas = { id ->
                        if (controlador.currentDestination?.route == SeccionMemoria.CRONOLOGIAS.ruta) {
                            entrada.savedStateHandle["memoria_consulta"] = ""
                            entrada.savedStateHandle["memoria_territorio"] = ""
                            entrada.savedStateHandle["memoria_acontecimiento"] = id.valor
                            controlador.navigate(SeccionMemoria.ATLAS.ruta) { launchSingleTop = true }
                        }
                    }, repositorioCompartido = repositorio)
                    SeccionMemoria.BIBLIOTECA -> {
                        val origen = controlador.previousBackStackEntry
                        val fuente = if (origen?.destination?.route == RUTA_DETALLE_MEMORIA) origen.savedStateHandle.get<String>("memoria_fuente")
                            ?.let { runCatching { IdMemoria(it) }.getOrNull() } else null
                        PantallaBibliotecaMemoria(alVolver = volver, alAbrirDetalle = { id ->
                            if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                        }, fuenteInicial = fuente, repositorioCompartido = repositorio)
                    }
                    SeccionMemoria.LECTURAS -> PantallaLecturasMemoria(progreso, volver)
                    SeccionMemoria.RUTAS -> PantallaRutasMemoria(alVolver = volver, alAbrirDetalle = { id ->
                        if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                    }, repositorioCompartido = repositorio)
                    SeccionMemoria.RETOS -> PantallaRetosMemoria(progresoLocal = progreso, alVolver = volver, alAbrirDetalle = { id ->
                        if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                    }, repositorioCompartido = repositorio)
                    SeccionMemoria.ARCHIVO -> PantallaArchivoVisual(alVolver = volver, alAbrirDetalle = { id ->
                        if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                    }, repositorioCompartido = repositorio)
                    SeccionMemoria.PASAPORTE -> PantallaPasaporteMemoria(progreso, volver, alAbrirDetalle = { id ->
                        if (controlador.currentBackStackEntry == entrada) controlador.navigate("historia/detalle/${id.valor}")
                    }, alAbrirLecturas = {
                        if (controlador.currentBackStackEntry == entrada) controlador.navigate(SeccionMemoria.LECTURAS.ruta) { launchSingleTop = true }
                    }, repositorioCompartido = repositorio)
                    else -> SeccionMemoriaPendiente(seccion, volver)
                }
            }
        }
    }
}
