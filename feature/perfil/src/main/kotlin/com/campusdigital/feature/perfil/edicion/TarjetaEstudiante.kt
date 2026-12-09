package com.campusdigital.feature.perfil.edicion

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TextoTarjeta
import com.campusdigital.core.model.Perfil

/**
 * Tarjeta estudiantil con los datos que el usuario decidió mostrar (plan 3.3).
 *
 * El nombre siempre aparece; el resto depende de [Perfil.tarjeta]. Teléfono y
 * correo están apagados por defecto. El semestre se muestra siempre porque lo
 * calcula el calendario académico y no se edita a mano.
 */
@Composable
fun TarjetaEstudiante(
    perfil: Perfil,
    modifier: Modifier = Modifier,
) {
    val preferencias = perfil.tarjeta
    val carrera =
        perfil.carrera.takeIf { preferencias.mostrarCarrera && it.isNotBlank() }

    TarjetaCampus(modifier = modifier) {
        TextoTarjeta(titulo = nombreVisible(perfil), detalle = carrera)

        val datos = datosVisibles(perfil)
        Spacer(modifier = Modifier.height(12.dp))
        datos.forEachIndexed { indice, (etiqueta, valor) ->
            if (indice > 0) {
                Spacer(modifier = Modifier.height(6.dp))
            }
            DatoDeTarjeta(etiqueta = etiqueta, valor = valor)
        }
    }
}

@Composable
private fun DatoDeTarjeta(
    etiqueta: String,
    valor: String,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = etiqueta,
            modifier = Modifier.weight(0.38f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = valor,
            modifier = Modifier.weight(0.62f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun nombreVisible(perfil: Perfil): String =
    listOf(perfil.nombre, if (perfil.tarjeta.mostrarApellido) perfil.apellido else "")
        .filter { it.isNotBlank() }
        .joinToString(" ")

private fun datosVisibles(perfil: Perfil): List<Pair<String, String>> =
    buildList {
        val tarjeta = perfil.tarjeta
        if (tarjeta.mostrarCodigo && perfil.codigo.isNotBlank()) {
            add("Código" to perfil.codigo)
        }
        if (tarjeta.mostrarCorreo && perfil.correo.isNotBlank()) {
            add("Correo" to perfil.correo)
        }
        if (tarjeta.mostrarTelefono && perfil.telefono.isNotBlank()) {
            add("Teléfono" to perfil.telefono)
        }
        if (tarjeta.mostrarYoutube && perfil.youtube.isNotBlank()) {
            add("YouTube" to perfil.youtube)
        }
        if (tarjeta.mostrarGithub && perfil.github.isNotBlank()) {
            add("GitHub" to perfil.github)
        }
        if (tarjeta.mostrarPaginaWeb && perfil.paginaWeb.isNotBlank()) {
            add("Página web" to perfil.paginaWeb)
        }
        add("Semestre" to perfil.semestre.toString())
    }
