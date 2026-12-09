package com.campusdigital.feature.perfil.edicion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.domain.perfil.CampoDePerfil

/**
 * Formulario de edición del perfil (plan 3.3).
 *
 * No guarda estado propio: recibe el borrador y avisa de cada cambio. La
 * validación se muestra por campo y las preferencias de la tarjeta se editan
 * con interruptores accesibles.
 */
@Composable
fun FormularioPerfil(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CamposDeDatos(estado = estado, acciones = acciones)
        PreferenciasDeTarjeta(estado = estado, acciones = acciones)
        Text(
            text =
                "El semestre actual es ${estado.perfil.semestre} y se calcula " +
                    "automáticamente a partir del calendario académico.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CamposDeDatos(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Datos", style = MaterialTheme.typography.titleMedium)
        CampoDeTexto(
            etiqueta = "Nombre",
            valor = estado.perfil.nombre,
            error = estado.errores[CampoDePerfil.NOMBRE],
            teclado = KeyboardType.Text,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.NOMBRE, it) },
            ayuda = "Obligatorio",
        )
        CampoDeTexto(
            etiqueta = "Apellido",
            valor = estado.perfil.apellido,
            error = estado.errores[CampoDePerfil.APELLIDO],
            teclado = KeyboardType.Text,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.APELLIDO, it) },
        )
        CampoDeTexto(
            etiqueta = "Carrera",
            valor = estado.perfil.carrera,
            error = estado.errores[CampoDePerfil.CARRERA],
            teclado = KeyboardType.Text,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.CARRERA, it) },
        )
        CampoDeTexto(
            etiqueta = "Código",
            valor = estado.perfil.codigo,
            error = estado.errores[CampoDePerfil.CODIGO],
            teclado = KeyboardType.Text,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.CODIGO, it) },
        )
        CampoDeTexto(
            etiqueta = "Correo",
            valor = estado.perfil.correo,
            error = estado.errores[CampoDePerfil.CORREO],
            teclado = KeyboardType.Email,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.CORREO, it) },
        )
        CampoDeTexto(
            etiqueta = "Teléfono",
            valor = estado.perfil.telefono,
            error = estado.errores[CampoDePerfil.TELEFONO],
            teclado = KeyboardType.Phone,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.TELEFONO, it) },
        )
        CampoDeTexto(
            etiqueta = "YouTube",
            valor = estado.perfil.youtube,
            error = estado.errores[CampoDePerfil.YOUTUBE],
            teclado = KeyboardType.Uri,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.YOUTUBE, it) },
        )
        CampoDeTexto(
            etiqueta = "GitHub",
            valor = estado.perfil.github,
            error = estado.errores[CampoDePerfil.GITHUB],
            teclado = KeyboardType.Uri,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.GITHUB, it) },
        )
        CampoDeTexto(
            etiqueta = "Página web",
            valor = estado.perfil.paginaWeb,
            error = estado.errores[CampoDePerfil.PAGINA_WEB],
            teclado = KeyboardType.Uri,
            onValueChange = { acciones.cambiarCampo(CampoDePerfil.PAGINA_WEB, it) },
        )
    }
}

@Composable
private fun CampoDeTexto(
    etiqueta: String,
    valor: String,
    error: ErrorDeOperacion?,
    teclado: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    ayuda: String? = null,
) {
    val textoAyuda = error?.mensaje ?: ayuda
    OutlinedTextField(
        value = valor,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        isError = error != null,
        label = { Text(text = etiqueta) },
        supportingText =
            if (textoAyuda == null) {
                null
            } else {
                { Text(text = textoAyuda) }
            },
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
    )
}

@Composable
private fun PreferenciasDeTarjeta(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
) {
    val tarjeta = estado.perfil.tarjeta
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Tarjeta estudiantil", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Elige qué datos se muestran. Teléfono y correo parten ocultos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar apellido",
            activado = tarjeta.mostrarApellido,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarApellido = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar carrera",
            activado = tarjeta.mostrarCarrera,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarCarrera = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar código",
            activado = tarjeta.mostrarCodigo,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarCodigo = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar correo",
            activado = tarjeta.mostrarCorreo,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarCorreo = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar teléfono",
            activado = tarjeta.mostrarTelefono,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarTelefono = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar YouTube",
            activado = tarjeta.mostrarYoutube,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarYoutube = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar GitHub",
            activado = tarjeta.mostrarGithub,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarGithub = valor) } },
        )
        InterruptorTarjeta(
            etiqueta = "Mostrar página web",
            activado = tarjeta.mostrarPaginaWeb,
            onCambiar = { valor -> acciones.cambiarPreferencia { it.copy(mostrarPaginaWeb = valor) } },
        )
    }
}

@Composable
private fun InterruptorTarjeta(
    etiqueta: String,
    activado: Boolean,
    onCambiar: (Boolean) -> Unit,
) {
    val seleccion =
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = activado,
                role = Role.Switch,
                onValueChange = onCambiar,
            )
    Row(
        modifier = seleccion.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiqueta,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = activado, onCheckedChange = null)
    }
}
