package com.campusdigital.navegacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.database.RepositorioAcademicoSql
import com.campusdigital.core.domain.academico.EncabezadoSira
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.importar.TabuladoAnalizado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.feature.importer.PantallaVistaPrevia

/** Confirma la identidad que se trasladará del SIRA al perfil. */
@Composable
internal fun RevisarImportacion(
    tabulado: TabuladoAnalizado,
    repositorio: RepositorioAcademicoSql,
    alCancelar: () -> Unit,
    alImportar: (ResultadoDeFusion) -> Unit,
) {
    val encabezado = tabulado.encabezado
    val datos: DatosImportadosEditables = viewModel { DatosImportadosEditables(encabezado) }
    PantallaVistaPrevia(
        programa =
            ProgramaAcademico(
                datos.codigoPrograma.trim(),
                datos.nombrePrograma.trim(),
                encabezado.programa?.jornada.orEmpty(),
            ),
        tabla = tabulado.tabla,
        guardar = { tabla, programa ->
            val perfil =
                Perfil(
                    nombre = datos.nombre.trim(),
                    apellido = datos.apellido.trim(),
                    codigo = encabezado.estudiante.codigo,
                    correo = encabezado.correoInstitucional.orEmpty(),
                )
            repositorio.importar(tabla, programa, perfil)
        },
        alImportar = alImportar,
        alCancelar = alCancelar,
        puedeConfirmar =
            datos.nombre.isNotBlank() && datos.codigoPrograma.isNotBlank() && datos.nombrePrograma.isNotBlank(),
    ) { habilitado ->
        TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Confirma tu perfil", style = MaterialTheme.typography.titleMedium)
                Text("Código estudiantil: ${encabezado.estudiante.codigo}")
                encabezado.correoInstitucional?.let { Text(it) }
                CampoImportado("Nombre", datos.nombre, { datos.nombre = it }, habilitado)
                CampoImportado("Apellidos", datos.apellido, { datos.apellido = it }, habilitado)
                if (encabezado.programa == null) {
                    CampoImportado("Código del programa", datos.codigoPrograma, { datos.codigoPrograma = it }, habilitado)
                    CampoImportado("Nombre del programa", datos.nombrePrograma, { datos.nombrePrograma = it }, habilitado)
                } else {
                    Text(datos.nombrePrograma)
                }
            }
        }
    }
}

private class DatosImportadosEditables(
    encabezado: EncabezadoSira,
) : ViewModel() {
    var nombre by mutableStateOf(encabezado.estudiante.nombre)
    var apellido by mutableStateOf("")
    var codigoPrograma by mutableStateOf(encabezado.programa?.codigo.orEmpty())
    var nombrePrograma by mutableStateOf(encabezado.programa?.nombre.orEmpty())
}

@Composable
private fun CampoImportado(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    habilitado: Boolean,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = habilitado,
    )
}
